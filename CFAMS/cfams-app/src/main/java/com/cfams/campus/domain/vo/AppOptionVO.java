package com.cfams.campus.domain.vo;

import lombok.Getter;
import lombok.Setter;

/** AppOption响应数据。 */
@Getter
@Setter
public class AppOptionVO {
    /** 选项值。 */
    private String value;

    /** 选项名称。 */
    private String label;
}
