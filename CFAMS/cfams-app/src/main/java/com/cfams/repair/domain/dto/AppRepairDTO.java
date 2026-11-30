package com.cfams.repair.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/** AppRepair白名单请求。 */
@Getter
@Setter
public class AppRepairDTO {
    @NotNull @Positive private Long assetId;

    /** 故障类型字典值。 */
    @NotBlank
    @Size(max = 32)
    private String faultType;

    /** 故障描述。 */
    @NotBlank
    @Size(max = 2000)
    private String faultDescription;

    /** 故障发生时间。 */
    @NotNull
    @PastOrPresent
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date faultTime;

    /** 故障现场位置。 */
    @NotBlank
    @Size(max = 200)
    private String faultLocation;
}
