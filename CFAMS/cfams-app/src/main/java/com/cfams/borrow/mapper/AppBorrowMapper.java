package com.cfams.borrow.mapper;

import com.cfams.borrow.domain.dto.*;
import com.cfams.borrow.domain.vo.*;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** Appborrow专属数据访问，不包含PC管理端操作。 */
public interface AppBorrowMapper {

    /**
     * 按筛选条件及数据范围查询借用单列表。
     *
     * @param query 查询条件及数据范围
     * @return 符合条件的借用单列表
     */
    List<AppBorrowVO> list(AppBorrowQueryDTO query);

    /**
     * 按数据范围查询最多100条待到期或逾期提醒的候选借用单。
     *
     * @param query 查询条件及数据范围
     * @return 符合条件的借用单列表
     */
    List<AppBorrowVO> reminderCandidates(AppBorrowQueryDTO query);

    /**
     * 按编号查询借用单及关联展示信息。
     *
     * @param id 借用单编号
     * @return 借用单记录，未查询到时返回空
     */
    AppBorrowVO find(@Param("id") Long id);

    /**
     * 按编号读取借用单，供事务内复核状态。
     *
     * @param id 借用单编号
     * @return 借用单记录，未查询到时返回空
     */
    @Select(
            "SELECT borrow_id,borrow_no,asset_id,asset_dept_id,applicant_user_id,purpose,"
                + " planned_start_time,planned_end_time,status,apply_time,audit_user_id,audit_time,audit_opinion,"
                + " voucher_token,actual_pickup_time,actual_return_time,cancel_user_id,cancel_time,cancel_reason"
                + " FROM ca_borrow WHERE borrow_id=#{id} FOR UPDATE ")
    @org.apache.ibatis.annotations.Options(
            flushCache = org.apache.ibatis.annotations.Options.FlushCachePolicy.TRUE,
            useCache = false)
    AppBorrowVO selectForChange(@Param("id") Long id);

    /**
     * 查询借还交接列表。
     *
     * @param query 查询条件及数据范围
     * @return 符合条件的交接单列表
     */
    List<AppHandoverVO> handovers(AppBorrowQueryDTO query);

    /**
     * 统计同一资产的重叠预约或逾期借用，排除当前借用单。
     *
     * @param borrow 待检查冲突的借用单
     * @return 符合条件的记录数
     */
    int conflicts(AppBorrowVO borrow);

    /**
     * 统计资产尚未结束的报修和维修任务。
     *
     * @param assetId 资产编号
     * @return 符合条件的记录数
     */
    @Select(
            "SELECT COUNT(*) FROM ca_repair WHERE asset_id=#{assetId} AND status IN"
                    + " ('0','1','2','3')")
    int activeRepairs(@Param("assetId") Long assetId);

    /**
     * 统计同一资产除当前单据外已领取但未归还的借用。
     *
     * @param assetId 资产编号
     * @param id 借用单编号
     * @return 符合条件的记录数
     */
    @Select(
            "SELECT COUNT(*) FROM ca_borrow WHERE asset_id=#{assetId} AND borrow_id != #{id} AND"
                    + " actual_pickup_time IS NOT NULL AND actual_return_time IS NULL")
    int unreturned(@Param("assetId") Long assetId, @Param("id") Long id);

    /**
     * 统计资产尚未完成审核的报废申请。
     *
     * @param assetId 资产编号
     * @return 符合条件的记录数
     */
    @Select("SELECT COUNT(*) FROM ca_scrap WHERE asset_id=#{assetId} AND status IN ('0','1')")
    int activeScraps(@Param("assetId") Long assetId);

    /** 创建本人借用申请，身份及部门由服务端赋值。 */
    @org.apache.ibatis.annotations.Insert(
            "INSERT INTO"
                + " ca_borrow(borrow_no,asset_id,applicant_user_id,applicant_dept_id,asset_dept_id,purpose,planned_start_time,planned_end_time,status,apply_time,create_by,create_time)"
                + " VALUES(#{borrowNo},#{assetId},#{applicantUserId},(SELECT dept_id FROM ca_person"
                + " WHERE user_id=#{applicantUserId} AND"
                + " status='0'),#{assetDeptId},#{purpose},#{plannedStartTime},#{plannedEndTime},'0',NOW(3),#{createBy},NOW(3))")
    @org.apache.ibatis.annotations.Options(useGeneratedKeys = true, keyProperty = "borrowId")
    int apply(AppBorrowVO borrow);

    /** 相同请求键重试时读取原交接，不跨单据重用。 */
    @Select(
            "SELECT handover_id,borrow_id,handover_type,request_user_id,status FROM ca_handover"
                    + " WHERE request_key=#{key}")
    AppHandoverVO byRequestKey(String key);

    /** 读取当前单据待确认的同类交接。 */
    @Select(
            "SELECT handover_id,borrow_id,handover_type,request_user_id,status FROM ca_handover"
                    + " WHERE borrow_id=#{id} AND handover_type=#{type} AND status='0' LIMIT 1")
    AppHandoverVO pending(@Param("id") Long id, @Param("type") String type);

    /** 创建待PC确认交接；不记录实际领取或归还时间。 */
    @org.apache.ibatis.annotations.Insert(
            "INSERT INTO"
                + " ca_handover(borrow_id,handover_type,request_key,request_user_id,request_time,request_note,status,create_by,create_time)"
                + " VALUES(#{h.borrowId},#{h.handoverType},#{key},#{h.requestUserId},NOW(3),#{h.requestNote},'0',#{actor},NOW(3))")
    @org.apache.ibatis.annotations.Options(useGeneratedKeys = true, keyProperty = "h.handoverId")
    int requestHandover(
            @Param("h") AppHandoverVO handover,
            @Param("key") String key,
            @Param("actor") String actor);

    /** 本人归还申请只允许3→4，不写实际归还时间。 */
    @org.apache.ibatis.annotations.Update(
            "UPDATE ca_borrow SET status='4',update_by=#{actor},update_time=NOW(3) WHERE"
                + " borrow_id=#{id} AND applicant_user_id=#{userId} AND status='3'")
    int requestReturn(
            @Param("id") Long id, @Param("userId") Long userId, @Param("actor") String actor);
}
