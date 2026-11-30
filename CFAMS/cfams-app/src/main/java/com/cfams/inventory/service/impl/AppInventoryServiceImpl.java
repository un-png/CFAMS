package com.cfams.inventory.service.impl;

import com.cfams.asset.domain.vo.*;
import com.cfams.asset.mapper.AppAssetMapper;
import com.cfams.asset.service.AppAssetService;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.campus.mapper.AppQueryMapper;
import com.cfams.common.exception.ServiceException;
import com.cfams.common.utils.SecurityUtils;
import com.cfams.identity.service.AppSessionService;
import com.cfams.inventory.domain.dto.AppInventoryDTO;
import com.cfams.inventory.domain.vo.*;
import com.cfams.inventory.mapper.AppInventoryMapper;
import com.cfams.inventory.service.AppInventoryService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 分配任务的现场采集和明细提交，不更新正式台账。 */
@Service
public class AppInventoryServiceImpl implements AppInventoryService {
    @Autowired private AppSessionService session;
    @Autowired private AppAssetService assets;
    @Autowired private AppQueryMapper query;
    @Autowired private AppInventoryMapper mapper;
    @Autowired private AppAssetMapper assetMapper;

    /** 执行authorize操作并遵守本人或任务归属约束。 */
    public Long authorize() {
        session.taskPermission("campus:inventory:execute");
        return session.requireBound();
    }

    /** 执行list操作并遵守本人或任务归属约束。 */
    public List<AppInventoryTaskVO> list(AppQueryDTO q, Long userId) {
        Long user = authorize();
        com.cfams.common.utils.PageUtils.startPage();
        return query.tasks(q, user);
    }

    /** 执行detail操作并遵守本人或任务归属约束。 */
    public AppInventoryTaskVO detail(Long id) {
        Long user = authorize();
        AppQueryDTO q = new AppQueryDTO();
        q.setTaskId(id);
        List<AppInventoryTaskVO> rows = query.tasks(q, user);
        AppInventoryTaskVO t = rows.isEmpty() ? null : rows.get(0);
        check(t != null && t.publishTime != null && query.assigned(id, user) == 1, "任务未分配给本人或尚未发布");
        return t;
    }

    /** 执行items操作并遵守本人或任务归属约束。 */
    public List<AppInventoryItemVO> items(Long taskId, Long userId) {
        detail(taskId);
        Long user = authorize();
        com.cfams.common.utils.PageUtils.startPage();
        return query.items(taskId, user);
    }

    /** 执行item操作并遵守本人或任务归属约束。 */
    public AppInventoryItemVO item(Long id) {
        AppInventoryItemVO i = mapper.item(id);
        check(i != null && Objects.equals(i.assignedUserId, authorize()), "盘点明细不属于本人");
        detail(i.taskId);
        return i;
    }

    private AppInventoryItemVO lockEditable(Long id) {
        AppInventoryItemVO initial = item(id);
        assets.lock(initial.assetId);
        AppInventoryTaskVO t = mapper.selectTaskForChange(initial.taskId);
        AppInventoryItemVO i = mapper.selectItemForChange(id);
        check(
                Objects.equals(i.assignedUserId, session.requireBound())
                        && query.assigned(t.taskId, i.assignedUserId) == 1,
                "分配关系已变化");
        check("1".equals(t.status) && t.publishTime != null, "任务当前不可采集");
        check(
                !"1".equals(i.reviewStatus)
                        && (i.checkedTime == null || "2".equals(i.reviewStatus)),
                "明细已提交或已复核");
        check(!LocalDateTime.now().isBefore(t.startTime), "尚未到任务开始时间");
        return i;
    }

    /** 执行collect操作并遵守本人或任务归属约束。 */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void collect(Long id, AppInventoryDTO request) {
        AppInventoryItemVO i = lockEditable(id);
        boolean missing = "1".equals(request.getMissingFlag());
        if (!missing) {
            assets.match(i.assetId, request.getQrToken());
            AppLocationVO l = assetMapper.location(request.getObservedLocationId());
            check(l != null && "0".equals(l.status), "现场场所无效");
            check(Arrays.asList("0", "1", "2").contains(request.getObservedCondition()), "请选择完好情况");
        }
        AppAssetRecordVO a = assetMapper.asset(i.assetId);
        boolean abnormal =
                missing
                        || !"0".equals(request.getObservedCondition())
                        || !Objects.equals(request.getObservedLocationId(), a.locationId);
        if (abnormal)
            check(
                    request.getCheckNote() != null && !request.getCheckNote().isBlank(),
                    "异常盘点必须填写说明");
        i.scanTime = missing ? null : LocalDateTime.now();
        i.observedLocationId = missing ? null : request.getObservedLocationId();
        i.observedCondition = missing ? null : request.getObservedCondition();
        i.missingFlag = request.getMissingFlag();
        i.checkNote = request.getCheckNote();
        i.createBy = SecurityUtils.getUsername();
        check(mapper.collect(i) == 1, "明细状态已变化");
    }

    /** 执行submit操作并遵守本人或任务归属约束。 */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void submit(Long id) {
        AppInventoryItemVO i = lockEditable(id);
        check("0".equals(i.reviewStatus), "退回明细请先重新采集");
        check(
                "1".equals(i.missingFlag)
                        || (i.scanTime != null
                                && i.observedLocationId != null
                                && i.observedCondition != null),
                "请先完成现场采集");
        check(
                mapper.submitItem(id, session.requireBound(), SecurityUtils.getUsername()) == 1,
                "明细已提交");
    }

    /** 执行writable操作并遵守本人或任务归属约束。 */
    public void writable(Long id) {
        lockEditable(id);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new ServiceException(message, 403);
    }
}
