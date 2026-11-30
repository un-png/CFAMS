package com.cfams.profile.domain.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

/** AppProfile白名单请求。 */
@Getter
@Setter
public class AppProfileDTO {
    /** 邮箱。 */
    @Email
    @Size(max = 50)
    private String email;

    /** 联系电话。 */
    @Pattern(regexp = "[0-9+ -]{0,11}")
    private String phonenumber;
}
