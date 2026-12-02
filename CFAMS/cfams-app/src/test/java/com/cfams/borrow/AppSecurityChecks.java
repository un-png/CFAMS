package com.cfams.borrow;

import com.cfams.asset.domain.vo.AppAssetStateVO;
import com.cfams.asset.service.AppAssetService;
import com.cfams.borrow.domain.dto.AppHandoverDTO;
import com.cfams.borrow.domain.vo.AppBorrowVO;
import com.cfams.borrow.domain.vo.AppHandoverVO;
import com.cfams.borrow.mapper.AppBorrowMapper;
import com.cfams.borrow.service.impl.AppBorrowServiceImpl;
import com.cfams.common.core.domain.entity.SysUser;
import com.cfams.common.core.domain.model.LoginUser;
import com.cfams.common.exception.ServiceException;
import com.cfams.identity.mapper.AppIdentityMapper;
import com.cfams.identity.service.impl.AppSessionServiceImpl;
import com.cfams.repair.domain.vo.AppRepairVO;
import com.cfams.repair.mapper.AppRepairMapper;
import com.cfams.repair.service.impl.AppRepairServiceImpl;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.*;
import java.util.*;

/** 无数据库安全与状态边界回归；真实行锁和事务交由隔离库验证。 */
public class AppSecurityChecks {
    private static int checks;
    private static int writes;
    private static int transitions;
    private static AppHandoverVO saved;
    private static boolean enabled = true;
    private static String personType = "1";
    private static boolean loginAllowed = true;

    private static List<String> permissions() {
        List<String> out = new ArrayList<>();
        if (loginAllowed) out.add("campus:app:login");
        // 故意保留旧菜单授权，验证不能覆盖人员类型。
        out.add("campus:app:use");
        out.add("campus:repair:execute");
        return out;
    }

    public static void main(String[] args) throws Exception {
        SysUser user = new SysUser();
        user.setUserId(20L);
        user.setUserName("app-check");
        LoginUser appLogin = new LoginUser(20L, 100L, user, Set.of());
        appLogin.setClientType(com.cfams.common.constant.ClientAccessConstants.APP);
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                appLogin, null, List.of()));
        AppSessionServiceImpl session = new AppSessionServiceImpl();
        com.cfams.framework.web.service.ClientAccessService access =
                new com.cfams.framework.web.service.ClientAccessService();
        inject(access, "sysClientAccessMapper", proxy(
                com.cfams.system.mapper.SysClientAccessMapper.class,
                (m, a) -> m.equals("activePermissions") ? permissions() : (enabled ? 1 : 0)));
        inject(session, "clientAccessService", access);
        inject(session, "appid", "checks");
        inject(
                session,
                "identity",
                proxy(
                        AppIdentityMapper.class,
                        (m, a) -> {
                            if (m.equals("profile")) {
                                var profile = new com.cfams.profile.domain.vo.AppProfileVO();
                                profile.setPersonType(personType);
                                return profile;
                            }
                            if (m.equals("activePermissions"))
                                return permissions();
                            return enabled ? 1 : 0;
                        }));
        check(session.requireBound() == 20L, "valid bound account");
        check(session.permissions().contains("campus:app:use"), "profile adds ordinary permission");
        check(!access.appPermissions(20L).contains("campus:app:use"), "framework whitelist unchanged");
        appLogin.setClientType("PC");
        reject(session::requireBound, "PC session remains rejected");
        appLogin.setClientType("APP");
        loginAllowed = false;
        reject(session::requireBound, "App login permission remains required");
        loginAllowed = true;
        enabled = false;
        reject(session::requireBound, "disabled account with old token");
        enabled = true;
        personType = "9";
        reject(() -> session.taskPermission("campus:repair:execute"), "unknown personnel type cannot use legacy task grant");
        personType = "1";
        AppBorrowVO borrow = new AppBorrowVO();
        borrow.borrowId = 7L;
        borrow.assetId = 3L;
        borrow.applicantUserId = 21L;
        borrow.status = "2";
        borrow.plannedStartTime = new Date(System.currentTimeMillis() - 1000);
        borrow.plannedEndTime = new Date(System.currentTimeMillis() + 60000);
        AppAssetStateVO asset = new AppAssetStateVO();
        asset.assetId = 3L;
        asset.assetStatus = "0";
        asset.conditionStatus = "0";
        asset.borrowEnabled = "1";
        AppBorrowServiceImpl service = new AppBorrowServiceImpl();
        inject(service, "session", session);
        inject(
                service,
                "assets",
                proxy(AppAssetService.class, (m, a) -> m.equals("lock") ? asset : null));
        inject(
                service,
                "mapper",
                proxy(
                        AppBorrowMapper.class,
                        (m, a) -> {
                            switch (m) {
                                case "find":
                                case "selectForChange":
                                    return borrow;
                                case "byRequestKey":
                                    return saved;
                                case "pending":
                                    return null;
                                case "requestHandover":
                                    saved = (AppHandoverVO) a[0];
                                    saved.handoverId = 9L;
                                    writes++;
                                    return 1;
                                case "requestReturn":
                                    check(
                                            Objects.equals(a[1], 20L),
                                            "only return application transition");
                                    transitions++;
                                    return 1;
                                default:
                                    return 0;
                            }
                        }));
        reject(() -> service.detail(7L), "foreign borrower");
        AppHandoverDTO request = new AppHandoverDTO();
        request.setRequestKey("first");
        request.setQrToken("asset-token");
        reject(() -> service.handover(7L, request, true), "foreign handover");
        check(writes == 0, "no unauthorized writes");
        borrow.applicantUserId = 20L;
        personType = "3";
        reject(() -> service.detail(7L), "own borrow rejected without ordinary permission");
        reject(() -> service.handovers(7L), "handover history rejected without ordinary permission");
        reject(() -> service.handover(7L, request, true), "pickup rejected without ordinary permission");
        reject(() -> service.handover(7L, request, false), "return rejected without ordinary permission");
        reject(() -> service.apply(null), "apply rejected before accessing request");
        reject(() -> service.query(new com.cfams.campus.domain.dto.AppQueryDTO()), "borrow list scope requires use");
        reject(() -> service.list(new com.cfams.borrow.domain.dto.AppBorrowQueryDTO()), "direct borrow list requires use");
        check(!session.permissions().contains("campus:app:use"), "ordinary revocation immediately reflected");
        personType = "1";
        service.handover(7L, request, true);
        check(
                writes == 1 && transitions == 0 && "2".equals(borrow.status),
                "pickup waits PC confirmation");
        service.handover(7L, request, true);
        check(writes == 1, "pickup retry is idempotent");
        saved = null;
        borrow.status = "3";
        request.setRequestKey("return");
        service.handover(7L, request, false);
        check(
                writes == 2 && transitions == 1 && borrow.actualReturnTime == null,
                "return does not confirm receipt");
        AppRepairServiceImpl repairService = new AppRepairServiceImpl();
        inject(repairService, "session", session);
        AppRepairVO repair = new AppRepairVO();
        repair.assetId = 3L;
        repair.reporterUserId = 20L;
        repair.repairerUserId = 21L;
        repair.status = "1";
        inject(
                repairService,
                "mapper",
                proxy(
                        AppRepairMapper.class,
                        (m, a) -> {
                            if (m.equals("find") || m.equals("selectForChange")) return repair;
                            throw new AssertionError("Must reject before repair write");
                        }));
        inject(repairService, "assets", proxy(AppAssetService.class, (m, a) -> asset));
        reject(
                () -> repairService.feedback(1L, "START", null),
                "reporter cannot execute someone else's assignment");
        personType = "3";
        reject(() -> repairService.detail(1L), "reporter requires ordinary permission");
        reject(() -> repairService.records(1L), "reporter records require ordinary permission");
        reject(() -> repairService.report(null), "report creation requires ordinary permission");
        reject(() -> repairService.query(new com.cfams.campus.domain.dto.AppQueryDTO(), false),
                "reporter list requires ordinary permission");
        reject(() -> repairService.list(new com.cfams.repair.domain.dto.AppRepairQueryDTO()),
                "direct reporter list requires ordinary permission");
        repair.repairerUserId = 20L;
        check(repairService.detail(1L) == repair, "assigned executor can read without ordinary permission");
        check(repairService.query(new com.cfams.campus.domain.dto.AppQueryDTO(), true)
                .getRepairerUserId().equals(20L), "task scope always uses current user");
        personType = "9";
        reject(() -> repairService.detail(1L), "executor revoked despite reporter ownership");
        personType = "1";
        check(repairService.detail(1L) == repair, "ordinary reporter independent of task permission");
        personType = "1";
        com.cfams.attachment.controller.AppAttachmentController attachment =
                new com.cfams.attachment.controller.AppAttachmentController();
        inject(
                attachment,
                "attachments",
                proxy(
                        com.cfams.attachment.service.AppAttachmentService.class,
                        (m, a) -> "https://example.invalid/signed-object"));
        com.cfams.common.core.domain.AjaxResult response = attachment.url(1L);
        check(
                "https://example.invalid/signed-object".equals(response.get("data")),
                "signed URL must be in data");
        check("操作成功".equals(response.get("msg")), "signed URL must not replace message");
        SecurityContextHolder.clearContext();
        System.out.println(
                "App security checks passed: " + checks + "; no database connection used.");
    }

    private interface Answer {
        Object call(String name, Object[] args);
    }

    private static <T> T proxy(Class<T> type, Answer answer) {
        return type.cast(
                Proxy.newProxyInstance(
                        type.getClassLoader(),
                        new Class<?>[] {type},
                        (p, m, a) -> answer.call(m.getName(), a)));
    }

    private static void inject(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static void check(boolean valid, String name) {
        if (!valid) throw new AssertionError(name);
        checks++;
    }

    private static void reject(Runnable action, String name) {
        try {
            action.run();
            throw new AssertionError(name);
        } catch (ServiceException expected) {
            checks++;
        }
    }
}
