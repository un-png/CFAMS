package com.cfams.repair.domain.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** AppFeedback白名单请求。 */
@Getter
@Setter
public class AppFeedbackDTO {
    /** 维修方案。 */
    @NotBlank
    @Size(max = 2000)
    private String repairPlan;

    /** 本次维修进度或完工说明。 */
    @NotBlank
    @Size(max = 2000)
    private String content;

    /** 累计维修费用。 */
    @NotNull
    @DecimalMin("0")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal repairCost;

    /** 1已修复，2无法修复。 */
    @Pattern(regexp = "[12]")
    private String repairResult;
}
