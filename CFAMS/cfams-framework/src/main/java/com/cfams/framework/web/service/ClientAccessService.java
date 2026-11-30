package com.cfams.framework.web.service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.cfams.common.constant.ClientAccessConstants;
import com.cfams.common.core.domain.model.LoginUser;
import com.cfams.common.exception.ServiceException;
import com.cfams.common.utils.SecurityUtils;
import com.cfams.system.mapper.SysClientAccessMapper;

/** 校验登录端来源及准入权限；业务接口仍需检查功能权限与数据归属。 */
@Service
public class ClientAccessService {
    @Autowired
    private SysClientAccessMapper sysClientAccessMapper;

    /** PC登录前检查后台准入权限；超级管理员在账号有效时保留后台入口。 */
    public void requirePcLogin(Long userId) {
        requireActiveUser(userId);
        if (!SecurityUtils.isAdmin(userId)
                && !sysClientAccessMapper.activePermissions(userId).contains(ClientAccessConstants.PC_LOGIN)) {
            throw new ServiceException("该账号未获准登录PC管理后台", 403);
        }
    }

    /** App登录需要明确的App角色权限，不通过人员类型或管理员身份自动授予。 */
    public void requireAppLogin(Long userId) {
        requireActiveUser(userId);
        if (!sysClientAccessMapper.activePermissions(userId).contains(ClientAccessConstants.APP_LOGIN)) {
            throw new ServiceException("该账号未获准使用App，请联系管理员分配App角色", 403);
        }
    }

    /** 按服务端会话来源及请求路径校验，随后重新计算该端有效权限。 */
    public void checkSession(LoginUser loginUser, String servletPath) {
        String expected = servletPath.startsWith("/app/") ? ClientAccessConstants.APP : ClientAccessConstants.PC;
        if (loginUser.getClientType() == null) {
            throw new ServiceException("登录会话已升级，请重新登录", 401);
        }
        if (!expected.equals(loginUser.getClientType())) {
            throw new ServiceException("当前登录会话不能访问另一端接口", 403);
        }
        // 被撤权或停用后仍允许用户从原端销毁自己的会话，不授予任何业务能力。
        if (ClientAccessConstants.APP.equals(expected) && "/app/auth/logout".equals(servletPath)) {
            return;
        }
        if (ClientAccessConstants.PC.equals(expected)) {
            requirePcLogin(loginUser.getUserId());
            loginUser.setPermissions(SecurityUtils.isAdmin(loginUser.getUserId())
                    ? Collections.singleton("*:*:*")
                    : new HashSet<>(sysClientAccessMapper.activePermissions(loginUser.getUserId())));
        } else {
            requireAppLogin(loginUser.getUserId());
            loginUser.setPermissions(appPermissions(loginUser.getUserId()));
        }
    }

    /** 返回App权限白名单，避免将PC管理权限或全局通配符交给App。 */
    public Set<String> appPermissions(Long userId) {
        Set<String> permissions = new HashSet<>(sysClientAccessMapper.activePermissions(userId));
        Set<String> allowed = new HashSet<>();
        allowed.add(ClientAccessConstants.APP_LOGIN);
        allowed.add(ClientAccessConstants.REPAIR_EXECUTE);
        allowed.add(ClientAccessConstants.INVENTORY_EXECUTE);
        permissions.retainAll(allowed);
        return permissions;
    }

    /** 已删除或已停用账号不能继续使用任何端的登录会话。 */
    private void requireActiveUser(Long userId) {
        if (userId == null || sysClientAccessMapper.activeUser(userId) != 1) {
            throw new ServiceException("账号不存在或已停用，请重新登录", 401);
        }
    }
}
