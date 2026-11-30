package com.cfams.identity.domain.dto;

import lombok.Getter;
import lombok.Setter;

import com.cfams.common.annotation.Excel;
import jakarta.validation.constraints.*;

/** 人员维护和名册导入参数；不接受绑定摘要和微信标识。 */
@Getter
@Setter
public class PersonSaveDTO {
    @NotBlank @Size(max = 32) @Excel(name = "学号或工号")
    private String personNo;
    /** 1学生、2教职工、3维修人员；人员类型不代替角色和任务权限。 */
    @NotBlank @Pattern(regexp = "[123]", message = "人员类型只能为1学生、2教职工或3维修人员")
    @Excel(name = "人员类型", readConverterExp = "1=学生,2=教职工,3=维修人员")
    private String personType;
    @NotBlank @Size(max = 50) @Excel(name = "姓名")
    private String realName;
    /** 未关联时自主填写；关联账号后必须等于账号当前部门。 */
    @NotNull @Positive @Excel(name = "部门ID")
    private Long deptId;
    @Positive @Excel(name = "关联用户ID")
    private Long userId;
    @NotBlank @Pattern(regexp = "[01]") @Excel(name = "状态", readConverterExp = "0=有效,1=停用")
    private String status = "0";
    @Size(max = 500) @Excel(name = "备注")
    private String remark;

}
