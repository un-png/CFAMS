package com.cfams.inventory.controller;

import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.common.core.controller.BaseController;
import com.cfams.common.core.domain.AjaxResult;
import com.cfams.common.core.page.TableDataInfo;
import com.cfams.identity.service.AppSessionService;
import com.cfams.inventory.domain.dto.AppInventoryDTO;
import com.cfams.inventory.service.AppInventoryService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** Appinventory业务入口，按身份和实际任务归属授权。 */
@RestController
@RequestMapping("/app")
public class AppInventoryController extends BaseController {
    @Autowired private AppSessionService session;

    @Autowired private AppInventoryService inventory;

    /** 办理/inventory-tasks对应业务；身份和归属由服务层校验。 */
    @GetMapping("/inventory-tasks")
    public TableDataInfo tasks(@Valid AppQueryDTO q) {
        Long user = inventory.authorize();
        return getDataTable(inventory.list(q, user));
    }

    /** 办理/inventory-tasks/{id}对应业务；身份和归属由服务层校验。 */
    @GetMapping("/inventory-tasks/{id}")
    public AjaxResult task(@PathVariable Long id) {
        return AjaxResult.success(inventory.detail(id));
    }

    /** 办理/inventory-tasks/{id}/items对应业务；身份和归属由服务层校验。 */
    @GetMapping("/inventory-tasks/{id}/items")
    public TableDataInfo items(@PathVariable Long id) {
        inventory.detail(id);
        Long user = session.requireBound();
        return getDataTable(inventory.items(id, user));
    }

    /** 办理/inventory-items/{id}对应业务；身份和归属由服务层校验。 */
    @PutMapping("/inventory-items/{id}")
    public AjaxResult collect(@PathVariable Long id, @Valid @RequestBody AppInventoryDTO r) {
        inventory.collect(id, r);
        return AjaxResult.success();
    }

    /** 办理/inventory-items/{id}/submit对应业务；身份和归属由服务层校验。 */
    @PostMapping("/inventory-items/{id}/submit")
    public AjaxResult submit(@PathVariable Long id) {
        inventory.submit(id);
        return AjaxResult.success();
    }
}
