package com.cfams.repair.controller;

import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.campus.domain.vo.AppIdVO;
import com.cfams.common.core.controller.BaseController;
import com.cfams.common.core.domain.AjaxResult;
import com.cfams.common.core.page.TableDataInfo;
import com.cfams.repair.domain.dto.AppFeedbackDTO;
import com.cfams.repair.domain.dto.AppRepairDTO;
import com.cfams.repair.domain.dto.AppRepairQueryDTO;
import com.cfams.repair.service.AppRepairService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** Apprepair业务入口，按身份和实际任务归属授权。 */
@RestController
@RequestMapping("/app")
public class AppRepairController extends BaseController {

    @Autowired private AppRepairService repairs;

    /** 办理/repairs对应业务；身份和归属由服务层校验。 */
    @GetMapping("/repairs")
    public TableDataInfo repairs(@Valid AppQueryDTO q) {
        AppRepairQueryDTO scoped = repairs.query(q, false);
        return getDataTable(repairs.list(scoped));
    }

    /** 办理/repairs对应业务；身份和归属由服务层校验。 */
    @PostMapping("/repairs")
    public AjaxResult repair(@Valid @RequestBody AppRepairDTO r) {
        AppIdVO out = new AppIdVO();
        out.setRepairId(repairs.report(r));
        return AjaxResult.success(out);
    }

    /** 办理/repairs/{id}对应业务；身份和归属由服务层校验。 */
    @GetMapping("/repairs/{id}")
    public AjaxResult repair(@PathVariable Long id) {
        return AjaxResult.success(repairs.detail(id));
    }

    /** 办理/repairs/{id}/records对应业务；身份和归属由服务层校验。 */
    @GetMapping("/repairs/{id}/records")
    public AjaxResult records(@PathVariable Long id) {
        return AjaxResult.success(repairs.records(id));
    }

    /** 办理/repair-tasks对应业务；身份和归属由服务层校验。 */
    @GetMapping("/repair-tasks")
    public TableDataInfo repairTasks(@Valid AppQueryDTO q) {
        AppRepairQueryDTO scoped = repairs.query(q, true);
        return getDataTable(repairs.list(scoped));
    }

    /** 办理/repair-tasks/{id}/accept对应业务；身份和归属由服务层校验。 */
    @PostMapping("/repair-tasks/{id}/accept")
    public AjaxResult accept(@PathVariable Long id) {
        AppIdVO out = new AppIdVO();
        out.setRecordId(repairs.feedback(id, "START", null));
        return AjaxResult.success(out);
    }

    /** 办理/repair-tasks/{id}/progress对应业务；身份和归属由服务层校验。 */
    @PostMapping("/repair-tasks/{id}/progress")
    public AjaxResult progress(@PathVariable Long id, @Valid @RequestBody AppFeedbackDTO r) {
        AppIdVO out = new AppIdVO();
        out.setRecordId(repairs.feedback(id, "PROGRESS", r));
        return AjaxResult.success(out);
    }

    /** 办理/repair-tasks/{id}/complete对应业务；身份和归属由服务层校验。 */
    @PostMapping("/repair-tasks/{id}/complete")
    public AjaxResult complete(@PathVariable Long id, @Valid @RequestBody AppFeedbackDTO r) {
        AppIdVO out = new AppIdVO();
        out.setRecordId(repairs.feedback(id, "SUBMIT", r));
        return AjaxResult.success(out);
    }
}
