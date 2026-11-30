package com.cfams.asset.service.impl;

import com.cfams.asset.domain.vo.AppAssetRecordVO;
import com.cfams.asset.domain.vo.AppAssetVO;
import com.cfams.asset.mapper.AppAssetMapper;
import com.cfams.asset.service.AppAssetService;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.campus.domain.vo.AppOptionsVO;
import com.cfams.campus.mapper.AppQueryMapper;
import com.cfams.common.exception.ServiceException;
import com.cfams.identity.service.AppSessionService;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/** 移动端资产白名单与稳定二维码解析。 */
@Service
public class AppAssetServiceImpl implements AppAssetService {
    @Autowired private AppSessionService session;
    @Autowired private AppQueryMapper query;
    @Autowired private AppAssetMapper assets;

    /** 执行list操作并遵守本人或任务归属约束。 */
    public List<AppAssetVO> list(AppQueryDTO q, Long userId) {
        session.taskPermission("campus:app:use");
        Long currentUser = session.requireBound();
        com.cfams.common.utils.PageUtils.startPage();
        return query.assets(q, currentUser);
    }

    /** 执行authorized操作并遵守本人或任务归属约束。 */
    public AppAssetRecordVO authorized(Long id) {
        Long userId = session.requireBound();
        if (query.visible(id, userId) != 1) throw new ServiceException("资产不存在或无权访问", 403);
        AppAssetRecordVO a = assets.asset(id);
        if (a == null) throw new ServiceException("资产不存在");
        return a;
    }

    /** 执行detail操作并遵守本人或任务归属约束。 */
    public AppAssetVO detail(Long id) {
        AppAssetVO out = new AppAssetVO();
        BeanUtils.copyProperties(authorized(id), out);
        return out;
    }

    /** 执行scan操作并遵守本人或任务归属约束。 */
    public AppAssetVO scan(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{16,64}"))
            throw new ServiceException("二维码格式无效");
        AppAssetRecordVO a = assets.assetByToken(token);
        if (a == null) throw new ServiceException("二维码未对应资产");
        return detail(a.assetId);
    }

    /** 执行match操作并遵守本人或任务归属约束。 */
    public void match(Long id, String token) {
        AppAssetRecordVO a = authorized(id);
        if (token == null || !token.equals(a.qrToken)) throw new ServiceException("扫码资产与业务资产不一致");
    }

    /** 执行options操作并遵守本人或任务归属约束。 */
    public AppOptionsVO options() {
        java.util.Set<String> permissions = session.permissions();
        if (!permissions.contains("campus:app:use")
                && !permissions.contains("campus:repair:execute")
                && !permissions.contains("campus:inventory:execute"))
            throw new ServiceException("未授予App业务权限", 403);
        AppOptionsVO out = new AppOptionsVO();
        out.setCategories(query.categories());
        out.setLocations(query.locations());
        out.setFaultTypes(query.faults());
        return out;
    }

    /** App仅锁定资产，不包含PC台账状态写入。 */
    public com.cfams.asset.domain.vo.AppAssetStateVO lock(Long id) {
        if (!org.springframework.transaction.support.TransactionSynchronizationManager
                .isActualTransactionActive()) {
            throw new IllegalStateException("资产锁必须位于业务事务内");
        }
        com.cfams.asset.domain.vo.AppAssetStateVO asset = assets.selectAssetForChange(id);
        if (asset == null) throw new ServiceException("资产不存在");
        return asset;
    }
}
