package com.cfams.asset.service;

import com.cfams.asset.domain.vo.AppAssetRecordVO;
import com.cfams.asset.domain.vo.AppAssetVO;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.campus.domain.vo.AppOptionsVO;

import java.util.List;

/** App端业务契约。 */
public interface AppAssetService {
    /** 在当前事务内锁定资产，用于App申请/现场操作的最新状态检查。 */
    com.cfams.asset.domain.vo.AppAssetStateVO lock(Long id);

    /** list：执行App业务及归属校验。 */
    List<AppAssetVO> list(AppQueryDTO q, Long userId);

    /** authorized：执行App业务及归属校验。 */
    AppAssetRecordVO authorized(Long id);

    /** detail：执行App业务及归属校验。 */
    AppAssetVO detail(Long id);

    /** scan：执行App业务及归属校验。 */
    AppAssetVO scan(String token);

    /** match：执行App业务及归属校验。 */
    void match(Long id, String token);

    /** options：执行App业务及归属校验。 */
    AppOptionsVO options();
}
