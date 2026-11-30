package com.cfams.campus.domain.vo;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/** AppOptions响应数据。 */
@Getter
@Setter
public class AppOptionsVO {
    /** 类别选项。 */
    private List<AppOptionVO> categories;

    /** 场所选项。 */
    private List<AppOptionVO> locations;

    /** 故障类型选项。 */
    private List<AppOptionVO> faultTypes;
}
