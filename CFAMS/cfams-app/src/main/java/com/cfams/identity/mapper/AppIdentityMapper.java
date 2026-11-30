package com.cfams.identity.mapper;

import com.cfams.common.entity.CaPerson;
import com.cfams.common.entity.CaWxBinding;
import com.cfams.profile.domain.dto.AppProfileDTO;
import com.cfams.profile.domain.vo.AppProfileVO;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** 微信专用身份查询，不复制人员管理CRUD。 */
public interface AppIdentityMapper {
    /** 通过服务端微信身份查绑定。 */
    @Select(
            "SELECT binding_id,user_id,appid,openid,status FROM ca_wx_binding WHERE appid=#{appid}"
                    + " AND openid=#{openid}")
    CaWxBinding binding(@Param("appid") String appid, @Param("openid") String openid);

    /** 实时检查校园身份及账号部门状态。 */
    @Select(
            "SELECT COUNT(*) FROM ca_wx_binding w JOIN ca_person p ON p.user_id=w.user_id JOIN"
                + " sys_user u ON u.user_id=w.user_id JOIN sys_dept d ON d.dept_id=u.dept_id WHERE"
                + " w.user_id=#{id} AND w.appid=#{appid} AND w.status='0' AND p.status='0' AND"
                + " u.status='0' AND u.del_flag='0' AND d.status='0' AND d.del_flag='0'")
    int bound(@Param("id") Long id, @Param("appid") String appid);

    /** 锁定名册供一次性凭据核验。 */
    @Select(
            "SELECT"
                + " person_id,person_no,real_name,dept_id,user_id,status,bind_token_hash,token_expire_time,token_used_time"
                + " FROM ca_person WHERE person_no=#{no} FOR UPDATE")
    CaPerson lockPerson(String no);

    /** 原子消费未过期绑定凭据。 */
    @Update(
            "UPDATE ca_person SET token_used_time=NOW(3),bind_token_hash=NULL,update_time=NOW(3)"
                    + " WHERE person_id=#{id} AND status='0' AND token_used_time IS NULL AND"
                    + " token_expire_time>NOW(3) AND bind_token_hash=#{hash}")
    int consume(@Param("id") Long id, @Param("hash") String hash);

    /** 保存唯一微信绑定。 */
    @Insert(
            "INSERT INTO"
                + " ca_wx_binding(user_id,appid,openid,bind_time,last_login_time,status,create_by,create_time)"
                + " VALUES(#{userId},#{appid},#{openid},NOW(3),NOW(3),'0','app-bind',NOW(3))")
    int bind(CaWxBinding binding);

    /** 记录微信成功登录时间。 */
    @Update("UPDATE ca_wx_binding SET last_login_time=NOW(3) WHERE binding_id=#{id} AND status='0'")
    int loginTime(Long id);

    /** 读取本人白名单资料。 */
    @Select(
            "SELECT"
                + " u.user_id,u.user_name,p.real_name,p.person_no,p.person_type,u.dept_id,d.dept_name,u.email,u.phonenumber"
                + " FROM sys_user u JOIN ca_person p ON p.user_id=u.user_id JOIN sys_dept d ON"
                + " d.dept_id=u.dept_id WHERE u.user_id=#{id}")
    AppProfileVO profile(Long id);

    /** 仅修改本人联系方式。 */
    @Update(
            "UPDATE sys_user SET email=#{p.email},phonenumber=#{p.phonenumber},update_time=NOW()"
                    + " WHERE user_id=#{id} AND status='0' AND del_flag='0'")
    int profileUpdate(@Param("id") Long id, @Param("p") AppProfileDTO p);

    /** 实时读取当前账号有效角色菜单权限，忽略旧令牌权限缓存。 */
    @Select(
            "SELECT DISTINCT m.perms FROM sys_menu m JOIN sys_role_menu rm ON rm.menu_id=m.menu_id"
                + " JOIN sys_role r ON r.role_id=rm.role_id JOIN sys_user_role ur ON"
                + " ur.role_id=r.role_id WHERE ur.user_id=#{userId} AND m.status='0' AND"
                + " r.status='0' AND r.del_flag='0'")
    List<String> activePermissions(Long userId);
}
