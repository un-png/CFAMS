package com.cfams.repair.service;

import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.repair.domain.dto.AppFeedbackDTO;
import com.cfams.repair.domain.dto.AppRepairDTO;
import com.cfams.repair.domain.dto.AppRepairQueryDTO;
import com.cfams.repair.domain.vo.*;

import org.springframework.transaction.annotation.*;

import java.util.*;

/** App端业务契约。 */
public interface AppRepairService {
    /** query：执行App业务及归属校验。 */
    AppRepairQueryDTO query(AppQueryDTO request, boolean task);

    /** list：执行App业务及归属校验。 */
    List<AppRepairVO> list(AppRepairQueryDTO q);

    /** detail：执行App业务及归属校验。 */
    AppRepairVO detail(Long id);

    /** records：执行App业务及归属校验。 */
    List<AppRepairRecordVO> records(Long id);

    /** report：执行App业务及归属校验。 */
    Long report(AppRepairDTO request);

    /** feedback：执行App业务及归属校验。 */
    Long feedback(Long id, String action, AppFeedbackDTO request);
}
