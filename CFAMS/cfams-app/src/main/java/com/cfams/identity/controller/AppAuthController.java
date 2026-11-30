package com.cfams.identity.controller;

import com.cfams.common.annotation.Anonymous;
import com.cfams.common.core.domain.AjaxResult;
import com.cfams.identity.domain.dto.AppBindDTO;
import com.cfams.identity.domain.dto.AppLoginDTO;
import com.cfams.identity.service.AppAuthService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** 微信登录和校园绑定入口。 */
@RestController
@RequestMapping("/app/auth")
public class AppAuthController {
    @Autowired private AppAuthService service;

    @Anonymous
    /** 办理/login对应业务；身份和归属由服务层校验。 */
    @PostMapping("/login")
    public AjaxResult login(@Valid @RequestBody AppLoginDTO request) {
        return AjaxResult.success(service.login(request));
    }

    @Anonymous
    /** 办理/bind对应业务；身份和归属由服务层校验。 */
    @PostMapping("/bind")
    public AjaxResult bind(@Valid @RequestBody AppBindDTO request) {
        return AjaxResult.success(service.bind(request));
    }

    /** 办理/logout对应业务；身份和归属由服务层校验。 */
    @PostMapping("/logout")
    public AjaxResult logout() {
        service.logout();
        return AjaxResult.success();
    }
}
