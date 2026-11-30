package com.cfams.borrow.domain.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

/** AppHandover白名单请求。 */
@Getter
@Setter
public class AppHandoverDTO {
    /** 资产二维码定位标识。 */
    @Size(max = 64)
    private String qrToken;

    /** 交接请求幂等键。 */
    @NotBlank
    @Size(max = 64)
    private String requestKey;

    /** 交接说明。 */
    @Size(max = 500)
    private String note;
}
