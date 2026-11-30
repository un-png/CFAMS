package com.cfams.borrow.domain.dto;

import com.cfams.campus.domain.dto.CampusQueryDTO;

import lombok.Getter;
import lombok.Setter;

/** 业务查询或请求数据对象。 */
@Getter
@Setter
public class BorrowQueryDTO extends CampusQueryDTO {

    /** 服务端限定交接所属借用单，不能扩大本人查询范围。 */
    @com.fasterxml.jackson.annotation.JsonIgnore private Long borrowId;

    private String applicant;

    private String handoverType;

    private String timing;

    private int remindHours = 24;
}
