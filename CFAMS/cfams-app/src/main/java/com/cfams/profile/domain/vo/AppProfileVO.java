package com.cfams.profile.domain.vo;

import lombok.Getter;
import lombok.Setter;

import java.util.Set;

/** AppProfile响应数据。 */
@Getter
@Setter
public class AppProfileVO {
    /** userId字段。 */
    private Long userId;

    /** userName字段。 */
    private String userName;

    /** realName字段。 */
    private String realName;

    /** 学号或工号。 */
    private String personNo;

    /** personType字段。 */
    private String personType;

    /** deptId字段。 */
    private Long deptId;

    /** deptName字段。 */
    private String deptName;

    /** 邮箱。 */
    private String email;

    /** 联系电话。 */
    private String phonenumber;

    /** 实时有效权限。 */
    private Set<String> permissions;
}
