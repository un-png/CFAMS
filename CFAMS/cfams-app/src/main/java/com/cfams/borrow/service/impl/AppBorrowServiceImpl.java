package com.cfams.borrow.service.impl;

import com.cfams.asset.domain.vo.AppAssetStateVO;
import com.cfams.asset.service.AppAssetService;
import com.cfams.borrow.domain.dto.AppBorrowDTO;
import com.cfams.borrow.domain.dto.AppBorrowQueryDTO;
import com.cfams.borrow.domain.dto.AppHandoverDTO;
import com.cfams.borrow.domain.vo.*;
import com.cfams.borrow.mapper.AppBorrowMapper;
import com.cfams.borrow.service.AppBorrowService;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.common.exception.ServiceException;
import com.cfams.common.utils.SecurityUtils;
import com.cfams.identity.service.AppSessionService;
import com.cfams.message.service.AppMessageService;
import com.cfams.system.service.ISysConfigService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;

/** 本人申请及交接登记；实际交接只由PC确认。 */
@Service
public class AppBorrowServiceImpl implements AppBorrowService {
    @Autowired private AppSessionService session;
    @Autowired private AppAssetService assets;
    @Autowired private AppBorrowMapper mapper;
    @Autowired private AppMessageService messages;
    @Autowired private ISysConfigService config;
    private TransactionTemplate reminderTransaction;

    @Autowired
    public void configureReminder(PlatformTransactionManager manager) {
        reminderTransaction = new TransactionTemplate(manager);
        reminderTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        reminderTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 执行query操作并遵守本人或任务归属约束。 */
    public AppBorrowQueryDTO query(AppQueryDTO request) {
        session.taskPermission("campus:app:use");
        AppBorrowQueryDTO q = new AppBorrowQueryDTO();
        q.setSelfUserId(session.requireBound());
        q.setKeyword(request.getKeyword());
        q.setStatus(request.getStatus());
        q.normalizeKeyword();
        return q;
    }

    /** 执行remind操作并遵守本人或任务归属约束。 */
    public void remind() {
        AppBorrowQueryDTO q = query(new AppQueryDTO());
        int hours = 24;
        try {
            hours = Integer.parseInt(config.selectConfigByKey("campus.borrow.remindHours"));
        } catch (NumberFormatException ignored) {
            /* 默认24小时 */
        }
        final int threshold = Math.max(1, Math.min(720, hours));
        q.setRemindHours(threshold);
        for (AppBorrowVO candidate : mapper.reminderCandidates(q)) {
            reminderTransaction.executeWithoutResult(
                    transaction -> {
                        assets.lock(candidate.assetId);
                        AppBorrowVO current = mapper.selectForChange(candidate.borrowId);
                        if (current == null
                                || !Objects.equals(current.applicantUserId, session.requireBound())
                                || !Arrays.asList("3", "4").contains(current.status)
                                || current.actualReturnTime != null
                                || current.plannedEndTime == null) return;
                        long remaining =
                                current.plannedEndTime.getTime() - System.currentTimeMillis();
                        if (remaining > threshold * 60L * 60L * 1000L) return;
                        String type = remaining < 0 ? "OVERDUE" : "DUE_SOON";
                        messages.notify(
                                current.applicantUserId,
                                "BORROW:" + current.borrowId + ":" + type,
                                type,
                                "BORROW",
                                current.borrowId,
                                remaining < 0 ? "借用已逾期" : "借用即将到期",
                                "借用单 " + current.borrowNo + " 请及时办理归还交接");
                    });
        }
    }

    /** 执行list操作并遵守本人或任务归属约束。 */
    public List<AppBorrowVO> list(AppBorrowQueryDTO q) {
        session.taskPermission("campus:app:use");
        q.setSelfUserId(session.requireBound());
        com.cfams.common.utils.PageUtils.startPage();
        return mapper.list(q);
    }

    /** 执行detail操作并遵守本人或任务归属约束。 */
    public AppBorrowVO detail(Long id) {
        session.taskPermission("campus:app:use");
        AppBorrowVO b = mapper.find(id);
        own(b);
        return b;
    }

    private void own(AppBorrowVO b) {
        session.taskPermission("campus:app:use");
        if (b == null || !Objects.equals(session.requireBound(), b.applicantUserId))
            throw new ServiceException("借用单不存在或不属于本人", 403);
    }

    /** 执行handovers操作并遵守本人或任务归属约束。 */
    public List<AppHandoverVO> handovers(Long id) {
        detail(id);
        AppBorrowQueryDTO q = query(new AppQueryDTO());
        q.setBorrowId(id);
        return mapper.handovers(q);
    }

    /** 执行apply操作并遵守本人或任务归属约束。 */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Long apply(AppBorrowDTO request) {
        session.taskPermission("campus:app:use");
        Long user = session.requireBound();
        AppAssetStateVO a = assets.lock(request.getAssetId());
        assets.authorized(a.assetId);
        check(
                "1".equals(a.borrowEnabled)
                        && "0".equals(a.conditionStatus)
                        && !Arrays.asList("2", "3").contains(a.assetStatus),
                "资产当前不可申请借用");
        check(
                request.getPlannedStartTime().getTime() >= System.currentTimeMillis() - 60000,
                "开始时间不能早于当前时间（允许60秒提交误差）");
        check(
                request.getPlannedEndTime().after(request.getPlannedStartTime())
                        && request.getPlannedEndTime().getTime() > System.currentTimeMillis(),
                "预约时段无效或已过期");
        AppBorrowVO b = new AppBorrowVO();
        b.borrowId = 0L;
        b.assetId = a.assetId;
        b.assetDeptId = a.deptId;
        b.applicantUserId = user;
        b.purpose = request.getPurpose();
        b.plannedStartTime = request.getPlannedStartTime();
        b.plannedEndTime = request.getPlannedEndTime();
        check(
                mapper.activeRepairs(a.assetId) == 0
                        && mapper.activeScraps(a.assetId) == 0
                        && mapper.conflicts(b) == 0,
                "资产存在维修、处置或预约冲突");
        b.borrowNo = "B" + UUID.randomUUID().toString().replace("-", "");
        b.createBy = SecurityUtils.getUsername();
        mapper.apply(b);
        return b.borrowId;
    }

    /** 执行handover操作并遵守本人或任务归属约束。 */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Long handover(Long id, AppHandoverDTO request, boolean pickup) {
        AppBorrowVO initial = detail(id);
        AppAssetStateVO a = assets.lock(initial.assetId);
        AppBorrowVO b = mapper.selectForChange(id);
        own(b);
        String type = pickup ? "1" : "2";
        AppHandoverVO existing = mapper.byRequestKey(request.getRequestKey());
        if (existing != null) {
            check(
                    Objects.equals(existing.borrowId, id)
                            && Objects.equals(existing.requestUserId, b.applicantUserId)
                            && type.equals(existing.handoverType),
                    "请求键已用于其他交接");
            return existing.handoverId;
        }
        check((pickup ? "2" : "3").equals(b.status), "借用状态不允许该交接申请");
        if (pickup) {
            assets.match(b.assetId, request.getQrToken());
            check(
                    b.plannedStartTime.getTime() <= System.currentTimeMillis()
                            && b.plannedEndTime.getTime() > System.currentTimeMillis(),
                    "不在领取时段");
            check(
                    "0".equals(a.assetStatus)
                            && "0".equals(a.conditionStatus)
                            && "1".equals(a.borrowEnabled)
                            && mapper.activeRepairs(a.assetId) == 0
                            && mapper.activeScraps(a.assetId) == 0
                            && mapper.unreturned(a.assetId, id) == 0,
                    "资产存在未归还或阻断业务");
        }
        AppHandoverVO pending = mapper.pending(id, type);
        if (pending != null) return pending.handoverId;
        AppHandoverVO h = new AppHandoverVO();
        h.borrowId = id;
        h.handoverType = type;
        h.requestUserId = b.applicantUserId;
        h.requestNote = request.getNote();
        mapper.requestHandover(h, request.getRequestKey(), SecurityUtils.getUsername());
        if (!pickup)
            check(
                    mapper.requestReturn(id, session.requireBound(), SecurityUtils.getUsername())
                            == 1,
                    "借用状态已变化");
        return h.handoverId;
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new ServiceException(message);
    }
}
