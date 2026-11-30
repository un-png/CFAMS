package com.cfams.campus.mapper;

import com.cfams.asset.domain.vo.AppAssetVO;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.campus.domain.vo.AppOptionVO;
import com.cfams.inventory.domain.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** App专用可见性和本人任务查询，不提供同表通用CRUD。 */
public interface AppQueryMapper {
    /** 查询用户可见资产。 */
    List<AppAssetVO> assets(@Param("q") AppQueryDTO q, @Param("userId") Long userId);

    /** 核验单件资产可见性。 */
    int visible(@Param("assetId") Long assetId, @Param("userId") Long userId);

    /** 查询分配任务及本人进度。 */
    List<AppInventoryTaskVO> tasks(@Param("q") AppQueryDTO q, @Param("userId") Long userId);

    /** 查询本人固定盘点清单。 */
    List<AppInventoryItemVO> items(@Param("taskId") Long taskId, @Param("userId") Long userId);

    /** 核验任务分配关系。 */
    @Select("SELECT COUNT(*) FROM ca_inventory_user WHERE task_id=#{taskId} AND user_id=#{userId}")
    int assigned(@Param("taskId") Long taskId, @Param("userId") Long userId);

    /** 读取有效类别选项。 */
    @Select(
            "SELECT category_id AS value,category_name AS label FROM ca_category WHERE status='0'"
                    + " ORDER BY order_num,category_id")
    List<AppOptionVO> categories();

    /** 读取有效场所选项。 */
    @Select(
            "SELECT location_id AS value,location_name AS label FROM ca_location WHERE status='0'"
                    + " ORDER BY order_num,location_id")
    List<AppOptionVO> locations();

    /** 读取有效故障类型。 */
    @Select(
            "SELECT dict_value AS value,dict_label AS label FROM sys_dict_data WHERE"
                    + " dict_type='ca_fault_type' AND status='0' ORDER BY dict_sort")
    List<AppOptionVO> faults();

    /** 统计本人未结束借用。 */
    @Select(
            "SELECT COUNT(*) FROM ca_borrow WHERE applicant_user_id=#{id} AND status IN"
                    + " ('0','2','3','4')")
    long borrowCount(Long id);

    /** 统计本人待执行维修。 */
    @Select("SELECT COUNT(*) FROM ca_repair WHERE repairer_user_id=#{id} AND status IN ('1','2')")
    long repairCount(Long id);

    /** 统计本人待采集任务。 */
    @Select(
            "SELECT COUNT(DISTINCT i.task_id) FROM ca_inventory_item i JOIN ca_inventory_task t ON"
                + " t.task_id=i.task_id JOIN ca_inventory_user u ON u.task_id=t.task_id AND"
                + " u.user_id=i.assigned_user_id WHERE i.assigned_user_id=#{id} AND t.status='1'"
                + " AND (i.checked_time IS NULL OR i.review_status='2')")
    long inventoryCount(Long id);

    /** 统计本人未读消息。 */
    @Select("SELECT COUNT(*) FROM ca_message WHERE receiver_user_id=#{id} AND read_flag='0'")
    long unreadCount(Long id);

    /** 定位维修记录所属单据。 */
    @Select("SELECT repair_id FROM ca_repair_record WHERE record_id=#{id}")
    Long recordRepair(Long id);

    /** 核验当前最新完工反馈归属。 */
    @Select(
            "SELECT COUNT(*) FROM ca_repair_record WHERE record_id=#{id} AND"
                + " operator_user_id=#{userId} AND action_type='SUBMIT' AND record_id=(SELECT"
                + " MAX(latest.record_id) FROM ca_repair_record latest WHERE"
                + " latest.repair_id=ca_repair_record.repair_id AND latest.action_type='SUBMIT')")
    int ownCompletion(@Param("id") Long id, @Param("userId") Long userId);
}
