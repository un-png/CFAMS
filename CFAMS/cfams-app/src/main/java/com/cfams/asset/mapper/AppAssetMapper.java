package com.cfams.asset.mapper;

import com.cfams.asset.domain.vo.*;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** Appasset专属数据访问，不包含PC管理端操作。 */
public interface AppAssetMapper {

    /** 读取指定场所的持久化详情。 */
    @Select(
            "SELECT location_id AS locationId, parent_id AS parentId, location_code AS"
                + " locationCode, location_name AS locationName, location_type AS locationType,"
                + " dept_id AS deptId, order_num AS orderNum, status, remark FROM ca_location WHERE"
                + " location_id=#{id}")
    AppLocationVO location(Long id);

    /** 读取指定资产及类别、场所、部门和责任人展示字段。 */
    AppAssetRecordVO asset(Long id);

    /** 通过稳定二维码定位标识查询资产详情。 */
    AppAssetRecordVO assetByToken(String token);

    /** 事务内锁定资产行；两端业务按资产、单据顺序串行复核。 */
    @Select(
            "SELECT asset_id AS assetId,asset_code AS assetCode,asset_name AS assetName,category_id"
                + " AS categoryId, dept_id AS deptId,location_id AS locationId,keeper_user_id AS"
                + " keeperUserId,asset_status AS assetStatus, condition_status AS"
                + " conditionStatus,borrow_enabled AS borrowEnabled,visibility, registered_time AS"
                + " registeredTime,scrapped_time AS scrappedTime,purchase_price AS purchasePrice"
                + " FROM ca_asset WHERE asset_id=#{id} FOR UPDATE ")
    @org.apache.ibatis.annotations.Options(
            flushCache = org.apache.ibatis.annotations.Options.FlushCachePolicy.TRUE,
            useCache = false)
    AppAssetStateVO selectAssetForChange(@Param("id") Long id);
}
