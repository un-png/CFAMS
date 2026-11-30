package com.cfams.borrow.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/** AppBorrow白名单请求。 */
@Getter
@Setter
public class AppBorrowDTO {
    @NotNull @Positive private Long assetId;

    /** 借用用途。 */
    @NotBlank
    @Size(max = 500)
    private String purpose;

    /** 预计开始时间。 */
    @NotNull
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date plannedStartTime;

    /** 预计归还时间。 */
    @NotNull
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date plannedEndTime;
}
