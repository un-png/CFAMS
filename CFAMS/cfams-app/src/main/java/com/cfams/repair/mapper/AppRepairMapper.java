package com.cfams.repair.mapper;

import com.cfams.repair.domain.dto.*;
import com.cfams.repair.domain.vo.*;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** Apprepair专属数据访问，不包含PC管理端操作。 */
public interface AppRepairMapper {

    /**
     * 按筛选条件及数据范围查询报修单列表。
     *
     * @param query 查询条件及数据范围
     * @return 符合条件的报修单列表
     */
    List<AppRepairVO> list(AppRepairQueryDTO query);

    /**
     * 按编号查询报修单及关联展示信息。
     *
     * @param id 报修单编号
     * @return 报修单记录，未查询到时返回空
     */
    AppRepairVO find(@Param("id") Long id);

    /**
     * 按编号读取报修单，供事务内复核状态。
     *
     * @param id 报修单编号
     * @return 报修单记录，未查询到时返回空
     */
    @Select(
            "SELECT repair_id,repair_no,asset_id,asset_dept_id,borrow_id,reporter_user_id,"
                + " fault_type,fault_description,fault_time,fault_location,report_time,status,"
                + " accept_user_id,accept_time,accept_opinion,repairer_user_id,assign_time,start_time,"
                + " repair_plan,repair_cost,repair_result,result_description,feedback_time,"
                + " verify_user_id,verify_time,verify_opinion FROM ca_repair WHERE repair_id=#{id}"
                + " FOR UPDATE ")
    @org.apache.ibatis.annotations.Options(
            flushCache = org.apache.ibatis.annotations.Options.FlushCachePolicy.TRUE,
            useCache = false)
    AppRepairVO selectForChange(@Param("id") Long id);

    /**
     * 按操作时间和记录编号查询维修过程记录。
     *
     * @param id 报修单编号
     * @return 按操作时间排序的维修过程记录列表
     */
    List<AppRepairRecordVO> records(@Param("id") Long id);

    /**
     * 插入维修过程记录并回填自增记录编号。
     *
     * @param record 维修过程记录
     * @return 影响行数
     */
    @Insert(
            "INSERT INTO"
                + " ca_repair_record(repair_id,action_type,from_status,to_status,operator_user_id,target_user_id,content,cost_snapshot,result_snapshot,action_time)"
                + " VALUES(#{repairId},#{actionType},#{fromStatus},#{toStatus},#{operatorUserId},#{targetUserId},#{content},#{costSnapshot},#{resultSnapshot},NOW(3))")
    @Options(useGeneratedKeys = true, useCache = false, keyProperty = "recordId")
    int record(AppRepairRecordVO record);

    /** 当前被指派人员按预期状态反馈，不包含核验逻辑。 */
    @org.apache.ibatis.annotations.Update(
            "UPDATE ca_repair SET status=#{next},start_time=CASE WHEN start_time IS NULL THEN"
                + " NOW(3) ELSE start_time"
                + " END,repair_plan=COALESCE(#{r.repairPlan},repair_plan),repair_cost=COALESCE(#{r.repairCost},repair_cost),repair_result=COALESCE(#{r.repairResult},repair_result),result_description=COALESCE(#{r.resultDescription},result_description),feedback_time=CASE"
                + " WHEN #{next}='3' THEN NOW(3) ELSE feedback_time"
                + " END,update_by=#{actor},update_time=NOW(3) WHERE repair_id=#{r.repairId} AND"
                + " status=#{expected} AND repairer_user_id=#{userId}")
    int feedback(
            @Param("r") AppRepairVO repair,
            @Param("expected") String expected,
            @Param("next") String next,
            @Param("userId") Long userId,
            @Param("actor") String actor);

    /** 校验有效故障类型。 */
    @Select(
            "SELECT COUNT(*) FROM sys_dict_data WHERE dict_type='ca_fault_type' AND"
                + " dict_value=#{type} AND status='0'")
    int validFault(String type);

    /** App创建本人报修并保留在途借用关联。 */
    @Insert(
            "INSERT INTO"
                + " ca_repair(repair_no,asset_id,borrow_id,reporter_user_id,asset_dept_id,fault_type,fault_description,fault_time,fault_location,report_time,status,create_by,create_time)"
                + " VALUES(#{repairNo},#{assetId},(SELECT borrow_id FROM ca_borrow WHERE"
                + " asset_id=#{assetId} AND status IN ('3','4') ORDER BY borrow_id DESC LIMIT"
                + " 1),#{reporterUserId},#{assetDeptId},#{faultType},#{faultDescription},#{faultTime},#{faultLocation},NOW(3),'0',#{createBy},NOW(3))")
    @Options(useGeneratedKeys = true, keyProperty = "repairId")
    int report(AppRepairVO repair);
}
