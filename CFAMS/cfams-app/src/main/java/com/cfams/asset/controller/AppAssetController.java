package com.cfams.asset.controller;

import com.cfams.asset.service.AppAssetService;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.common.core.controller.BaseController;
import com.cfams.common.core.domain.AjaxResult;
import com.cfams.common.core.page.TableDataInfo;
import com.cfams.identity.service.AppSessionService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** Appasset业务入口，按身份和实际任务归属授权。 */
@RestController
@RequestMapping("/app")
public class AppAssetController extends BaseController {
    @Autowired private AppSessionService session;
    @Autowired private AppAssetService assets;

    /** 办理/options对应业务；身份和归属由服务层校验。 */
    @GetMapping("/options")
    public AjaxResult options() {
        return AjaxResult.success(assets.options());
    }

    /** 办理/assets对应业务；身份和归属由服务层校验。 */
    @GetMapping("/assets")
    public TableDataInfo assets(@Valid AppQueryDTO q) {
        Long id = session.requireBound();
        return getDataTable(assets.list(q, id));
    }

    /** 办理/assets/{id}对应业务；身份和归属由服务层校验。 */
    @GetMapping("/assets/{id}")
    public AjaxResult asset(@PathVariable Long id) {
        return AjaxResult.success(assets.detail(id));
    }

    /** 办理/assets/scan对应业务；身份和归属由服务层校验。 */
    @GetMapping("/assets/scan")
    public AjaxResult scan(@RequestParam String token) {
        return AjaxResult.success(assets.scan(token));
    }
}
