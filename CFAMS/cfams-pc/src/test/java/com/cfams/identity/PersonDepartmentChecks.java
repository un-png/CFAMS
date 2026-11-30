package com.cfams.identity;

import com.cfams.campus.TestInjection;
import com.cfams.campus.service.CampusAccessService;
import com.cfams.common.core.domain.entity.SysUser;
import com.cfams.common.core.domain.model.LoginUser;
import com.cfams.common.exception.ServiceException;
import com.cfams.identity.domain.dto.PersonSaveDTO;
import com.cfams.identity.mapper.CampusIdentityMapper;
import com.cfams.identity.service.impl.CampusIdentityServiceImpl;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.lang.reflect.Proxy;
import java.util.Collections;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** 校验关联部门不能反向覆盖账号，纯内存回归不写数据库。 */
public class PersonDepartmentChecks {
    private static int writes;

    /** 检查部门一致、伪造部门、不关联账号及无效账号四个保存场景。 */
    public static void main(String[] args) throws Exception {
        SysUser actor = new SysUser();
        actor.setUserId(1L);
        actor.setUserName("admin");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new LoginUser(1L, 103L, actor, Collections.singleton("*:*:*")), null));
        SysUser linked = new SysUser();
        linked.setUserId(100L);
        linked.setDeptId(104L);
        CampusIdentityMapper mapper = (CampusIdentityMapper) Proxy.newProxyInstance(
                PersonDepartmentChecks.class.getClassLoader(), new Class<?>[] {CampusIdentityMapper.class},
                (proxy, method, values) -> {
                    switch (method.getName()) {
                        case "selectActiveUser": return ((Long) values[0]) == 100L ? linked : null;
                        case "activeDepartment": return 1;
                        case "duplicate": return 0;
                        case "insert": writes++; return 1;
                        default: throw new AssertionError("Unexpected write/query: " + method.getName());
                    }
                });
        CampusAccessService access = (CampusAccessService) Proxy.newProxyInstance(
                PersonDepartmentChecks.class.getClassLoader(), new Class<?>[] {CampusAccessService.class},
                (proxy, method, values) -> null);
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            CampusIdentityServiceImpl service = TestInjection.inject(new CampusIdentityServiceImpl(),
                    "campusIdentityMapper", mapper, "campusAccessService", access, "validator", factory.getValidator());
            PersonSaveDTO dto = new PersonSaveDTO();
            dto.setPersonNo("DEPT-CHECK");
            dto.setRealName("部门检查");
            dto.setPersonType("3");
            dto.setUserId(100L);
            dto.setDeptId(104L);
            service.save(null, dto);
            require(writes == 1 && linked.getDeptId() == 104L, "Matching save failed");
            dto.setDeptId(103L);
            denied(service, dto);
            require(writes == 1 && linked.getDeptId() == 104L, "Forged department was written");
            dto.setUserId(null);
            service.save(null, dto);
            require(writes == 2, "Unlinked personnel cannot choose department");
            dto.setUserId(999L);
            denied(service, dto);
            require(writes == 2, "Invalid account was written");
            System.out.println("Person department checks passed: matching, mismatch, unlinked, inactive account; no database writes.");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /** 验证非法关联请求在持久化前被拒绝。 */
    private static void denied(CampusIdentityServiceImpl service, PersonSaveDTO dto) {
        try {
            service.save(null, dto);
            throw new AssertionError("Expected rejection");
        } catch (ServiceException expected) {
            // 预期业务拒绝。
        }
    }

    /** 不符合预期时中止回归。 */
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
