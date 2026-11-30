package com.cfams.repair.domain.vo;

import com.cfams.common.entity.CaRepairRecord;

import lombok.Getter;
import lombok.Setter;

/** 查询投影：持久化字段继承实体，附加展示字段；保持原JSON字段集合。 */
@Getter
@Setter
public class AppRepairRecordVO extends CaRepairRecord {

    public String operatorName;
}
