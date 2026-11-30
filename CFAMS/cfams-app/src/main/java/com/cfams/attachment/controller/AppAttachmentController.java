package com.cfams.attachment.controller;

import com.cfams.attachment.service.AppAttachmentService;
import com.cfams.common.core.controller.BaseController;
import com.cfams.common.core.domain.AjaxResult;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** Appattachment业务入口，按身份和实际任务归属授权。 */
@RestController
@RequestMapping("/app")
public class AppAttachmentController extends BaseController {

    @Autowired private AppAttachmentService attachments;

    /** 办理/attachments对应业务；身份和归属由服务层校验。 */
    @GetMapping("/attachments")
    public AjaxResult attachments(@RequestParam String bizType, @RequestParam Long bizId) {
        return AjaxResult.success(attachments.list(bizType, bizId));
    }

    /** 办理/attachments对应业务；身份和归属由服务层校验。 */
    @PostMapping("/attachments")
    public AjaxResult upload(
            @RequestParam String bizType,
            @RequestParam Long bizId,
            @RequestParam MultipartFile file)
            throws IOException {
        return AjaxResult.success(attachments.upload(bizType, bizId, file));
    }

    /** 办理/attachments/{id}/url对应业务；身份和归属由服务层校验。 */
    @GetMapping("/attachments/{id}/url")
    public AjaxResult url(@PathVariable Long id) {
        return AjaxResult.success("操作成功", attachments.url(id));
    }
}
