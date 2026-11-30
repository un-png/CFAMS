package com.cfams.profile.service.impl;

import com.cfams.campus.mapper.AppQueryMapper;
import com.cfams.common.exception.ServiceException;
import com.cfams.identity.mapper.AppIdentityMapper;
import com.cfams.identity.service.AppSessionService;
import com.cfams.profile.domain.dto.AppProfileDTO;
import com.cfams.profile.domain.vo.AppProfileVO;
import com.cfams.profile.domain.vo.AppTodosVO;
import com.cfams.profile.service.AppProfileService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Set;

/** 本人资料和业务待办计数。 */
@Service
public class AppProfileServiceImpl implements AppProfileService {
    @Autowired private AppSessionService session;
    @Autowired private AppIdentityMapper mapper;
    @Autowired private AppQueryMapper query;

    /** 执行profile操作并遵守本人或任务归属约束。 */
    public AppProfileVO profile() {
        AppProfileVO p = mapper.profile(session.requireBound());
        p.setPermissions(session.permissions());
        return p;
    }

    /** 执行update操作并遵守本人或任务归属约束。 */
    public void update(AppProfileDTO request) {
        if (mapper.profileUpdate(session.requireBound(), request) != 1)
            throw new ServiceException("账号状态已变化");
    }

    /** 执行todos操作并遵守本人或任务归属约束。 */
    public AppTodosVO todos() {
        Long id = session.requireBound();
        Set<String> permissions = session.permissions();
        AppTodosVO out = new AppTodosVO();
        if (permissions.contains("campus:app:use"))
            out.setBorrowCount(query.borrowCount(id));
        out.setUnreadCount(query.unreadCount(id));
        if (permissions.contains("campus:repair:execute"))
            out.setRepairCount(query.repairCount(id));
        if (permissions.contains("campus:inventory:execute"))
            out.setInventoryCount(query.inventoryCount(id));
        return out;
    }
}
