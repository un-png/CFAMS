package com.cfams.inventory.domain.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

/** AppInventory白名单请求。 */
@Getter
@Setter
public class AppInventoryDTO {
    /** 资产二维码定位标识。 */
    @Size(max = 64)
    private String qrToken;

    /** 现场场所主键。 */
    private Long observedLocationId;

    /** 现场完好状态。 */
    @Pattern(regexp = "[012]")
    private String observedCondition;

    /** 疑似丢失标记。 */
    @NotNull
    @Pattern(regexp = "[01]")
    private String missingFlag;

    /** 现场核对说明。 */
    @Size(max = 1000)
    private String checkNote;
}
