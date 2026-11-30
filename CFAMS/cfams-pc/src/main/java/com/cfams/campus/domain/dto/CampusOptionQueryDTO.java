package com.cfams.campus.domain.dto;

import com.cfams.campus.domain.dto.CampusQueryDTO;

/** 业务下拉选项查询条件；关键词用于人员或资产搜索，授权范围由服务端填充。 */
public class CampusOptionQueryDTO extends CampusQueryDTO {
    /** 精确回显关联账号；数据范围校验仍然生效。 */
    @lombok.Getter
    @lombok.Setter
    private Long userId;
}
