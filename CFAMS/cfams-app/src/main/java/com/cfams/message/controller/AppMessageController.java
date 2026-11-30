package com.cfams.message.controller;

import com.cfams.borrow.service.AppBorrowService;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.common.core.controller.BaseController;
import com.cfams.common.core.domain.AjaxResult;
import com.cfams.common.core.page.TableDataInfo;
import com.cfams.message.domain.dto.AppMessageQueryDTO;
import com.cfams.message.service.AppMessageService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Appmessage业务入口，按身份和实际任务归属授权。 */
@RestController
@RequestMapping("/app")
public class AppMessageController extends BaseController {

    @Autowired private AppBorrowService borrows;
    @Autowired private com.cfams.identity.service.AppSessionService session;

    @Autowired private AppMessageService messages;

    /** 办理/messages对应业务；身份和归属由服务层校验。 */
    @GetMapping("/messages")
    public TableDataInfo messages(@Valid AppQueryDTO q) {
        if (session.permissions().contains("campus:app:use")) borrows.remind();
        AppMessageQueryDTO scoped = new AppMessageQueryDTO();
        scoped.setKeyword(q.getKeyword());
        scoped.setStatus(q.getReadStatus());
        return getDataTable(messages.list(scoped));
    }

    /** 办理/messages/{id}对应业务；身份和归属由服务层校验。 */
    @GetMapping("/messages/{id}")
    public AjaxResult message(@PathVariable Long id) {
        return AjaxResult.success(messages.detail(id));
    }

    /** 办理/messages/read对应业务；身份和归属由服务层校验。 */
    @PutMapping("/messages/read")
    public AjaxResult read(@RequestBody List<Long> ids) {
        messages.read(ids);
        return AjaxResult.success();
    }
}
