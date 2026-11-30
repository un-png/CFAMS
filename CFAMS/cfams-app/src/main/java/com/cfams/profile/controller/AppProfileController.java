package com.cfams.profile.controller;

import com.cfams.borrow.service.AppBorrowService;
import com.cfams.common.core.controller.BaseController;
import com.cfams.common.core.domain.AjaxResult;
import com.cfams.identity.service.AppSessionService;
import com.cfams.profile.domain.dto.AppProfileDTO;
import com.cfams.profile.service.AppProfileService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** Appprofile业务入口，按身份和实际任务归属授权。 */
@RestController
@RequestMapping("/app")
public class AppProfileController extends BaseController {

    @Autowired private AppBorrowService borrows;
    @Autowired private AppSessionService session;

    @Autowired private AppProfileService profile;

    /** 办理/profile对应业务；身份和归属由服务层校验。 */
    @GetMapping("/profile")
    public AjaxResult profile() {
        return AjaxResult.success(profile.profile());
    }

    /** 办理/profile对应业务；身份和归属由服务层校验。 */
    @PutMapping("/profile")
    public AjaxResult profile(@Valid @RequestBody AppProfileDTO r) {
        profile.update(r);
        return AjaxResult.success();
    }

    /** 办理/profile/todos对应业务；身份和归属由服务层校验。 */
    @GetMapping("/profile/todos")
    public AjaxResult todos() {
        if (session.permissions().contains("campus:app:use")) borrows.remind();
        return AjaxResult.success(profile.todos());
    }
}
