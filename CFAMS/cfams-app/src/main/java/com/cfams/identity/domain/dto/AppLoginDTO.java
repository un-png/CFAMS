package com.cfams.identity.domain.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

/** AppLogin白名单请求。 */
@Getter
@Setter
public class AppLoginDTO {
    /** 微信一次性登录code。 */
    @NotBlank
    @Size(max = 256)
    private String code;
}
