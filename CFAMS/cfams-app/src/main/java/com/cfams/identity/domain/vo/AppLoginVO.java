package com.cfams.identity.domain.vo;

import lombok.Getter;
import lombok.Setter;

/** AppLogin响应数据。 */
@Getter
@Setter
public class AppLoginVO {
    /** 是否需要校园绑定。 */
    private boolean bindRequired;

    /** 服务端签发的短期绑定会话。 */
    private String bindTicket;

    /** 登录令牌。 */
    private String token;
}
