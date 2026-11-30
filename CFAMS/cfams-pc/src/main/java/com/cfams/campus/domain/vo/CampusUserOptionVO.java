package com.cfams.campus.domain.vo;

import lombok.Getter;
import lombok.Setter;

/** 关联账号选项及其当前部门；不包含账号敏感信息。 */
@Getter
@Setter
public class CampusUserOptionVO extends CampusOptionVO {
    private Long deptId;
    private String deptName;
}
