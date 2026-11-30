package com.cfams.campus.domain.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

/** AppQuery白名单请求。 */
@Getter
@Setter
public class AppQueryDTO {
    /** 盘点任务主键。 */
    private Long taskId;

    /** 搜索关键词。 */
    @Size(max = 100)
    private String keyword;

    /** 业务状态筛选。 */
    @Size(max = 1)
    private String status;

    /** categoryId字段。 */
    private Long categoryId;

    /** locationId字段。 */
    private Long locationId;

    /** assetStatus字段。 */
    @Pattern(regexp = "[0123]")
    private String assetStatus;

    /** conditionStatus字段。 */
    @Pattern(regexp = "[012]")
    private String conditionStatus;

    /** 消息已读状态筛选。 */
    @Pattern(regexp = "[01]")
    private String readStatus;
}
