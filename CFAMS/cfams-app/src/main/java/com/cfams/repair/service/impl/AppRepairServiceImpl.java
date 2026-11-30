package com.cfams.repair.service.impl;

import com.cfams.asset.domain.vo.AppAssetStateVO;
import com.cfams.asset.service.AppAssetService;
import com.cfams.borrow.mapper.AppBorrowMapper;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.common.exception.ServiceException;
import com.cfams.common.utils.SecurityUtils;
import com.cfams.identity.service.AppSessionService;
import com.cfams.repair.domain.dto.AppFeedbackDTO;
import com.cfams.repair.domain.dto.AppRepairDTO;
import com.cfams.repair.domain.dto.AppRepairQueryDTO;
import com.cfams.repair.domain.vo.*;
import com.cfams.repair.mapper.AppRepairMapper;
import com.cfams.repair.service.AppRepairService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.util.*;

/** 本人报修和被指派任务执行，核验结单保留PC。 */
@Service
public class AppRepairServiceImpl implements AppRepairService {
    @Autowired private AppSessionService session;
    @Autowired private AppAssetService assets;
    @Autowired private AppRepairMapper mapper;
    @Autowired private AppBorrowMapper borrow;

    /** 执行query操作并遵守本人或任务归属约束。 */
    public AppRepairQueryDTO query(AppQueryDTO request, boolean task) {
        Long id = session.requireBound();
        AppRepairQueryDTO q = new AppRepairQueryDTO();
        q.setSelfUserId(id);
        if (task) {
            session.taskPermission("campus:repair:execute");
            q.setRepairerUserId(id);
        } else {
            session.taskPermission("campus:app:use");
            q.setReporterUserId(id);
        }
        q.setKeyword(request.getKeyword());
        q.setStatus(request.getStatus());
        q.normalizeKeyword();
        return q;
    }

    /** 执行list操作并遵守本人或任务归属约束。 */
    public List<AppRepairVO> list(AppRepairQueryDTO q) {
        Long user = session.requireBound();
        q.setSelfUserId(user);
        if (q.getRepairerUserId() != null) {
            session.taskPermission("campus:repair:execute");
            q.setRepairerUserId(user);
            q.setReporterUserId(null);
        } else {
            session.taskPermission("campus:app:use");
            q.setReporterUserId(user);
        }
        com.cfams.common.utils.PageUtils.startPage();
        return mapper.list(q);
    }

    /** 执行detail操作并遵守本人或任务归属约束。 */
    public AppRepairVO detail(Long id) {
        AppRepairVO r = mapper.find(id);
        if (r == null) throw new ServiceException("报修不存在", 403);
        Long user = session.requireBound();
        if (!(Objects.equals(user, r.reporterUserId)
                && session.permissions().contains("campus:app:use"))) {
            session.taskPermission("campus:repair:execute");
            check(Objects.equals(user, r.repairerUserId), "不是本人报修或指派任务");
        }
        return r;
    }

    /** 执行records操作并遵守本人或任务归属约束。 */
    public List<AppRepairRecordVO> records(Long id) {
        detail(id);
        return mapper.records(id);
    }

    /** 执行report操作并遵守本人或任务归属约束。 */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Long report(AppRepairDTO request) {
        session.taskPermission("campus:app:use");
        Long user = session.requireBound();
        AppAssetStateVO a = assets.lock(request.getAssetId());
        assets.authorized(a.assetId);
        check(!"3".equals(a.assetStatus) && borrow.activeScraps(a.assetId) == 0, "资产已注销或处置中");
        check(borrow.activeRepairs(a.assetId) == 0, "该资产已有未结报修");
        check(mapper.validFault(request.getFaultType()) > 0, "故障类型无效");
        AppRepairVO r = new AppRepairVO();
        r.repairNo = "R" + UUID.randomUUID().toString().replace("-", "");
        r.assetId = a.assetId;
        r.assetDeptId = a.deptId;
        r.reporterUserId = user;
        r.faultType = request.getFaultType();
        r.faultDescription = request.getFaultDescription();
        r.faultTime = request.getFaultTime();
        r.faultLocation = request.getFaultLocation();
        r.createBy = SecurityUtils.getUsername();
        mapper.report(r);
        return r.repairId;
    }

    /** 执行feedback操作并遵守本人或任务归属约束。 */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Long feedback(Long id, String action, AppFeedbackDTO request) {
        session.taskPermission("campus:repair:execute");
        AppRepairVO initial = detail(id);
        assets.lock(initial.assetId);
        AppRepairVO r = mapper.selectForChange(id);
        Long user = session.requireBound();
        check(Objects.equals(user, r.repairerUserId), "维修任务已改派");
        boolean start = "START".equals(action);
        boolean complete = "SUBMIT".equals(action);
        String expected = start ? "1" : "2";
        String next = complete ? "3" : "2";
        check(expected.equals(r.status), "维修状态不允许该操作");
        if (!start) {
            check(request != null, "反馈不能为空");
            if (complete)
                check(Arrays.asList("1", "2").contains(request.getRepairResult()), "请选择维修结果");
            r.repairPlan = request.getRepairPlan();
            r.repairCost = request.getRepairCost();
            r.resultDescription = request.getContent();
            if (complete) r.repairResult = request.getRepairResult();
        }
        check(
                mapper.feedback(r, expected, next, user, SecurityUtils.getUsername()) == 1,
                "任务状态或指派已变化");
        AppRepairRecordVO record = new AppRepairRecordVO();
        record.repairId = id;
        record.actionType = action;
        record.fromStatus = expected;
        record.toStatus = next;
        record.operatorUserId = user;
        record.content = start ? "维修人员接单" : request.getContent();
        record.costSnapshot = start ? null : request.getRepairCost();
        record.resultSnapshot = complete ? request.getRepairResult() : null;
        mapper.record(record);
        return record.recordId;
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new ServiceException(message);
    }
}
