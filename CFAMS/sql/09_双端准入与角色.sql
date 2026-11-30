-- 可重复执行：只补充权限和角色模板，不按人员类型自动分配用户角色。
-- 升级后旧会话需要重新登录。超级管理员user_id=1保留PC入口。
START TRANSACTION;

INSERT INTO sys_menu
    (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,icon,create_by,create_time,remark)
SELECT '终端访问权限',0,99,'client-access',1,1,'M','1','0','#','admin',NOW(),
       '隐藏的授权分组；PC与App登录资格分别配置，不作为页面入口'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='client-access');
SET @client_menu = (SELECT MIN(menu_id) FROM sys_menu WHERE parent_id=0 AND path='client-access');

INSERT INTO sys_menu (menu_name,parent_id,order_num,path,menu_type,visible,status,perms,create_by,create_time,remark)
SELECT 'PC后台登录',@client_menu,1,'#','F','1','0','campus:pc:login','admin',NOW(),
       '允许登录PC；业务接口仍检查对应菜单权限和数据范围'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms='campus:pc:login');
INSERT INTO sys_menu (menu_name,parent_id,order_num,path,menu_type,visible,status,perms,create_by,create_time,remark)
SELECT 'App登录使用',@client_menu,2,'#','F','1','0','campus:app:login','admin',NOW(),
       '允许已绑定有效校园身份使用App；维修和盘点任务需额外授权'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms='campus:app:login');

INSERT INTO sys_role (role_name,role_key,role_sort,data_scope,status,del_flag,create_by,create_time,remark)
SELECT 'App普通用户','campus_app_user',20,'5','0','0','admin',NOW(),'学生和教职工可共用；不含PC登录及任务执行权限'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='campus_app_user');
INSERT INTO sys_role (role_name,role_key,role_sort,data_scope,status,del_flag,create_by,create_time,remark)
SELECT 'App维修执行人员','campus_app_repairer',21,'5','0','0','admin',NOW(),'App登录及本人被指派维修任务；不含PC权限，普通业务另行授权'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='campus_app_repairer');
INSERT INTO sys_role (role_name,role_key,role_sort,data_scope,status,del_flag,create_by,create_time,remark)
SELECT 'PC资产管理员','campus_pc_manager',22,'3','0','0','admin',NOW(),'本部门校园业务管理；不含系统用户角色管理及App任务执行权限'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='campus_pc_manager');

INSERT INTO sys_role_menu(role_id,menu_id)
SELECT r.role_id,m.menu_id FROM sys_role r JOIN sys_menu m
ON (m.menu_id=@client_menu OR m.perms='campus:app:login'
    OR (r.role_key='campus_app_repairer' AND m.perms='campus:repair:execute'))
WHERE r.role_key IN ('campus_app_user','campus_app_repairer') AND r.del_flag='0'
AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id=r.role_id AND rm.menu_id=m.menu_id);

INSERT INTO sys_role_menu(role_id,menu_id)
SELECT r.role_id,m.menu_id FROM sys_role r JOIN sys_menu m
ON (m.menu_id=@client_menu OR m.perms='campus:pc:login'
    OR (m.perms LIKE 'campus:%' AND m.perms NOT IN
        ('campus:app:login','campus:app:use','campus:repair:execute','campus:inventory:execute'))
    OR (m.menu_type='M' AND (m.path LIKE '/campus/%' OR m.path LIKE 'campus/%')))
WHERE r.role_key='campus_pc_manager' AND r.del_flag='0'
AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id=r.role_id AND rm.menu_id=m.menu_id);

-- 原有超级管理员角色仅补PC准入项，不借此授予App使用资格。
INSERT INTO sys_role_menu(role_id,menu_id)
SELECT r.role_id,m.menu_id FROM sys_role r JOIN sys_menu m
ON (m.menu_id=@client_menu OR m.perms='campus:pc:login')
WHERE r.role_key='admin' AND r.del_flag='0'
AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id=r.role_id AND rm.menu_id=m.menu_id);
COMMIT;
