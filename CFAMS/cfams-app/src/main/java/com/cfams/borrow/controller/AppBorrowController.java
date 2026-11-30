package com.cfams.borrow.controller;

import com.cfams.borrow.domain.dto.AppBorrowDTO;
import com.cfams.borrow.domain.dto.AppBorrowQueryDTO;
import com.cfams.borrow.domain.dto.AppHandoverDTO;
import com.cfams.borrow.service.AppBorrowService;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.campus.domain.vo.AppIdVO;
import com.cfams.common.core.controller.BaseController;
import com.cfams.common.core.domain.AjaxResult;
import com.cfams.common.core.page.TableDataInfo;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** Appborrow业务入口，按身份和实际任务归属授权。 */
@RestController
@RequestMapping("/app")
public class AppBorrowController extends BaseController {

    @Autowired private AppBorrowService borrows;

    /** 办理/borrows对应业务；身份和归属由服务层校验。 */
    @GetMapping("/borrows")
    public TableDataInfo borrows(@Valid AppQueryDTO q) {
        borrows.remind();
        AppBorrowQueryDTO scoped = borrows.query(q);
        return getDataTable(borrows.list(scoped));
    }

    /** 办理/borrows对应业务；身份和归属由服务层校验。 */
    @PostMapping("/borrows")
    public AjaxResult borrow(@Valid @RequestBody AppBorrowDTO r) {
        AppIdVO out = new AppIdVO();
        out.setBorrowId(borrows.apply(r));
        return AjaxResult.success(out);
    }

    /** 办理/borrows/{id}对应业务；身份和归属由服务层校验。 */
    @GetMapping("/borrows/{id}")
    public AjaxResult borrow(@PathVariable Long id) {
        return AjaxResult.success(borrows.detail(id));
    }

    /** 办理/borrows/{id}/handovers对应业务；身份和归属由服务层校验。 */
    @GetMapping("/borrows/{id}/handovers")
    public AjaxResult handovers(@PathVariable Long id) {
        return AjaxResult.success(borrows.handovers(id));
    }

    /** 办理/borrows/{id}/pickup对应业务；身份和归属由服务层校验。 */
    @PostMapping("/borrows/{id}/pickup")
    public AjaxResult pickup(@PathVariable Long id, @Valid @RequestBody AppHandoverDTO r) {
        AppIdVO out = new AppIdVO();
        out.setHandoverId(borrows.handover(id, r, true));
        return AjaxResult.success(out);
    }

    /** 办理/borrows/{id}/return对应业务；身份和归属由服务层校验。 */
    @PostMapping("/borrows/{id}/return")
    public AjaxResult returnRequest(@PathVariable Long id, @Valid @RequestBody AppHandoverDTO r) {
        AppIdVO out = new AppIdVO();
        out.setHandoverId(borrows.handover(id, r, false));
        return AjaxResult.success(out);
    }
}
