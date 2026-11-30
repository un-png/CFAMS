package com.cfams.asset.domain.vo;

import lombok.Getter;
import lombok.Setter;

/** AppAsset响应数据。 */
@Getter
@Setter
public class AppAssetVO {
    /** 资产主键。 */
    private Long assetId;

    /** assetCode字段。 */
    private String assetCode;

    /** assetName字段。 */
    private String assetName;

    /** categoryId字段。 */
    private Long categoryId;

    /** categoryName字段。 */
    private String categoryName;

    /** specification字段。 */
    private String specification;

    /** deptId字段。 */
    private Long deptId;

    /** deptName字段。 */
    private String deptName;

    /** locationId字段。 */
    private Long locationId;

    /** locationName字段。 */
    private String locationName;

    /** keeperName字段。 */
    private String keeperName;

    /** assetStatus字段。 */
    private String assetStatus;

    /** conditionStatus字段。 */
    private String conditionStatus;

    /** borrowEnabled字段。 */
    private String borrowEnabled;
}
