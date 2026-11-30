-- 既有库补充维修人员类型；已经存在值3时不重复插入，不改变已有角色权限。
INSERT INTO sys_dict_data
    (dict_sort, dict_label, dict_value, dict_type, status, create_by, create_time, remark)
SELECT 3, '维修人员', '3', 'ca_person_type', '0', 'admin', NOW(),
       '校园人员类型：维修人员，编码3；App权限和页面显示另行按角色、任务权限控制'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict_data WHERE dict_type = 'ca_person_type' AND dict_value = '3'
);

-- 只同步字段说明，不改变字段长度、非空约束或既有人员数据。
ALTER TABLE ca_person MODIFY COLUMN person_type char(1) NOT NULL COMMENT '1学生；2教职工；3维修人员';
