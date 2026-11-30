package com.cfams.inventory.mapper;

import com.cfams.inventory.domain.vo.*;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** Appinventory专属数据访问，不包含PC管理端操作。 */
public interface AppInventoryMapper {

    /** 读取指定盘点任务，供事务内校验及更新使用。 */
    @Select(
            "SELECT t.task_id AS taskId,t.task_no AS taskNo,t.task_name AS taskName,t.dept_id AS"
                + " deptId, t.scope_dept_id AS scopeDeptId,t.scope_location_id AS"
                + " scopeLocationId,t.scope_category_id AS scopeCategoryId, t.start_time AS"
                + " startTime,t.end_time AS endTime,t.status,t.publisher_user_id AS"
                + " publisherUserId, t.publish_time AS publishTime,t.submit_time AS"
                + " submitTime,t.complete_user_id AS completeUserId, t.complete_time AS"
                + " completeTime,t.create_by AS createBy,t.create_time AS createTime, t.update_time"
                + " AS updateTime,t.remark FROM ca_inventory_task t WHERE t.task_id=#{id} FOR"
                + " UPDATE ")
    @org.apache.ibatis.annotations.Options(
            flushCache = org.apache.ibatis.annotations.Options.FlushCachePolicy.TRUE,
            useCache = false)
    AppInventoryTaskVO selectTaskForChange(Long id);

    /** 按主键查询单条盘点明细；所属任务权限由服务层校验。 */
    @Select(
            "SELECT i.item_id AS itemId,i.task_id AS taskId,i.asset_id AS"
                + " assetId,i.assigned_user_id AS assignedUserId, i.base_snapshot AS"
                + " baseSnapshot,i.scan_time AS scanTime,i.checked_user_id AS checkedUserId,"
                + " i.checked_time AS checkedTime,i.observed_location_id AS observedLocationId,"
                + " i.observed_condition AS observedCondition,i.missing_flag AS"
                + " missingFlag,i.check_note AS checkNote, i.review_status AS"
                + " reviewStatus,i.review_user_id AS reviewUserId,i.review_time AS reviewTime,"
                + " i.review_note AS reviewNote,i.review_snapshot AS"
                + " reviewSnapshot,i.resolved_location_id AS resolvedLocationId,"
                + " i.resolved_condition AS resolvedCondition,i.repair_id AS repairId,i.scrap_id AS"
                + " scrapId FROM ca_inventory_item i WHERE i.item_id=#{id}")
    AppInventoryItemVO item(Long id);

    /** 读取指定盘点明细，供事务内复核使用。 */
    @Select(
            "SELECT i.item_id AS itemId,i.task_id AS taskId,i.asset_id AS"
                + " assetId,i.assigned_user_id AS assignedUserId, i.base_snapshot AS"
                + " baseSnapshot,i.scan_time AS scanTime,i.checked_user_id AS checkedUserId,"
                + " i.checked_time AS checkedTime,i.observed_location_id AS observedLocationId,"
                + " i.observed_condition AS observedCondition,i.missing_flag AS"
                + " missingFlag,i.check_note AS checkNote, i.review_status AS"
                + " reviewStatus,i.review_user_id AS reviewUserId,i.review_time AS reviewTime,"
                + " i.review_note AS reviewNote,i.review_snapshot AS"
                + " reviewSnapshot,i.resolved_location_id AS resolvedLocationId,"
                + " i.resolved_condition AS resolvedCondition,i.repair_id AS repairId,i.scrap_id AS"
                + " scrapId FROM ca_inventory_item i WHERE i.item_id=#{id} FOR UPDATE ")
    @org.apache.ibatis.annotations.Options(
            flushCache = org.apache.ibatis.annotations.Options.FlushCachePolicy.TRUE,
            useCache = false)
    AppInventoryItemVO selectItemForChange(Long id);

    /** 保存现场草稿；不改正式台账或已复核记录。 */
    @Update(
            "UPDATE ca_inventory_item SET"
                + " scan_time=#{scanTime},checked_user_id=NULL,checked_time=NULL,observed_location_id=#{observedLocationId},observed_condition=#{observedCondition},missing_flag=#{missingFlag},check_note=#{checkNote},review_status='0',update_by=#{createBy},update_time=NOW(3)"
                + " WHERE item_id=#{itemId} AND assigned_user_id=#{assignedUserId} AND"
                + " review_status IN ('0','2') AND (checked_time IS NULL OR review_status='2')")
    int collect(AppInventoryItemVO item);

    /** 提交已采集的本人明细供PC复核，提交后冻结。 */
    @Update(
            "UPDATE ca_inventory_item SET"
                + " checked_user_id=#{userId},checked_time=NOW(3),update_by=#{actor},update_time=NOW(3)"
                + " WHERE item_id=#{id} AND assigned_user_id=#{userId} AND checked_time IS NULL AND"
                + " review_status='0'")
    int submitItem(
            @Param("id") Long id, @Param("userId") Long userId, @Param("actor") String actor);
}
