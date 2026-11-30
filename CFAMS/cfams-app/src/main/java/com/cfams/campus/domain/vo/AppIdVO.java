package com.cfams.campus.domain.vo;

import lombok.Getter;
import lombok.Setter;

/** AppId响应数据。 */
@Getter
@Setter
public class AppIdVO {
    /** 借用单主键。 */
    private Long borrowId;

    /** 报修单主键。 */
    private Long repairId;

    /** 交接记录主键。 */
    private Long handoverId;

    /** 维修过程主键。 */
    private Long recordId;
}
