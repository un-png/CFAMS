package com.cfams.identity.service.impl;

import com.cfams.common.exception.ServiceException;
import com.cfams.common.utils.SecurityUtils;
import com.cfams.identity.mapper.AppIdentityMapper;
import com.cfams.identity.service.AppSessionService;
import com.cfams.profile.domain.vo.AppProfileVO;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

/** 每次业务访问重新核验账号、名册、绑定及有效权限。 */
@Service
public class AppSessionServiceImpl implements AppSessionService {
    @Autowired private AppIdentityMapper identity;
    @Autowired private com.cfams.framework.web.service.ClientAccessService clientAccessService;

    @Value("${campus.wechat.appid:${CFAMS_WECHAT_APPID:}}")
    private String appid;

    /** 执行requireBound操作并遵守本人或任务归属约束。 */
    public Long requireBound() {
        if (!com.cfams.common.constant.ClientAccessConstants.APP.equals(SecurityUtils.getLoginUser().getClientType())) {
            throw new ServiceException("请使用App登录会话访问", 403);
        }
        Long id = SecurityUtils.getUserId();
        clientAccessService.requireAppLogin(id);
        if (appid.isBlank() || identity.bound(id, appid) != 1)
            throw new ServiceException("校园身份未绑定、账号/名册/绑定已停用或微信appid未配置", 403);
        return id;
    }

    /** 执行taskPermission操作并遵守本人或任务归属约束。 */
    public void taskPermission(String permission) {
        if (!permissions().contains(permission))
            throw new ServiceException("当前人员类型不能执行此业务，请联系管理员核对人员名册", 403);
    }

    /** 执行permissions操作并遵守本人或任务归属约束。 */
    public Set<String> permissions() {
        Long id = requireBound();
        Set<String> permissions = new HashSet<>(clientAccessService.appPermissions(id));
        AppProfileVO profile = identity.profile(id);
        String type = profile == null ? null : profile.getPersonType();
        if ("1".equals(type) || "2".equals(type))
            permissions.add("campus:app:use");
        if ("2".equals(type))
            permissions.add("campus:inventory:execute");
        if ("3".equals(type))
            permissions.add("campus:repair:execute");
        return permissions;
    }

    /** 执行appid操作并遵守本人或任务归属约束。 */
    public String appid() {
        return appid;
    }
}
