package com.cfams.identity.domain.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

/** AppBind白名单请求。 */
@Getter
@Setter
public class AppBindDTO {
    /** 服务端签发的短期绑定会话。 */
    @NotBlank
    @Size(max = 64)
    private String bindTicket;

    /** 学号或工号。 */
    @NotBlank
    @Size(max = 32)
    private String personNo;

    /** PC发放的一次性绑定凭据。 */
    @NotBlank
    @Size(max = 128)
    private String credential;
}
