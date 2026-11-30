package com.cfams.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 两端会话准入所需的实时账号与角色权限查询。 */
public interface SysClientAccessMapper {
    /** 仅有效且未删除的账号可以使用已有会话。 */
    @Select("SELECT COUNT(*) FROM sys_user WHERE user_id=#{userId} AND status='0' AND del_flag='0'")
    int activeUser(@Param("userId") Long userId);

    /** 查询有效角色和菜单授予的真实权限，不使用登录时缓存的旧权限。 */
    List<String> activePermissions(@Param("userId") Long userId);
}
