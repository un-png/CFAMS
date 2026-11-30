-- 在09_双端准入与角色.sql之后执行；仅补普通业务权限，不授予登录或PC权限。
-- 不修改用户角色绑定，不为维修角色自动授予普通业务权限。
START TRANSACTION;

INSERT INTO sys_role (role_name,role_key,role_sort,data_scope,status,del_flag,create_by,create_time,remark)
SELECT 'App普通用户','campus_app_user',20,'5','0','0','admin',NOW(),
       '普通资产查询、本人借还及报修；登录资格由09脚本单独配置'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='campus_app_user');

INSERT INTO sys_menu
    (menu_name,parent_id,order_num,path,menu_type,visible,status,perms,create_by,create_time,remark)
SELECT 'App普通业务',
       COALESCE((SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='client-access'),0),
       3,'#','F','1','0','campus:app:use','admin',NOW(),
       '普通资产列表、借还及本人报修；身份类型不自动授予此权限'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms='campus:app:use');

INSERT INTO sys_role_menu(role_id,menu_id)
SELECT r.role_id,m.menu_id FROM sys_role r CROSS JOIN sys_menu m
WHERE r.role_key='campus_app_user' AND r.del_flag='0' AND m.perms='campus:app:use'
AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id=r.role_id AND rm.menu_id=m.menu_id);

COMMIT;
