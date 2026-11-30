-- 关联账号的人员部门以sys_user.dept_id为准；未关联人员保持原部门。
-- 执行前建议备份以下查询结果；只修复有效存在的部门，不修改业务历史快照。
SELECT p.person_id,p.user_id,p.dept_id AS old_dept_id,u.dept_id AS account_dept_id
FROM ca_person p JOIN sys_user u ON u.user_id=p.user_id
JOIN sys_dept d ON d.dept_id=u.dept_id
WHERE NOT (p.dept_id <=> u.dept_id);

START TRANSACTION;
UPDATE ca_person p
JOIN sys_user u ON u.user_id=p.user_id
JOIN sys_dept d ON d.dept_id=u.dept_id
SET p.dept_id=u.dept_id,p.update_by='dept_sync_migration',p.update_time=NOW(3)
WHERE NOT (p.dept_id <=> u.dept_id);
COMMIT;
