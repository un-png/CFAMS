package com.cfams.inventory.service;

import com.cfams.asset.domain.vo.*;
import com.cfams.campus.domain.dto.AppQueryDTO;
import com.cfams.inventory.domain.dto.AppInventoryDTO;
import com.cfams.inventory.domain.vo.*;

import org.springframework.transaction.annotation.*;

import java.util.*;

/** App端业务契约。 */
public interface AppInventoryService {
    /** authorize：执行App业务及归属校验。 */
    Long authorize();

    /** list：执行App业务及归属校验。 */
    List<AppInventoryTaskVO> list(AppQueryDTO q, Long userId);

    /** detail：执行App业务及归属校验。 */
    AppInventoryTaskVO detail(Long id);

    /** items：执行App业务及归属校验。 */
    List<AppInventoryItemVO> items(Long taskId, Long userId);

    /** item：执行App业务及归属校验。 */
    AppInventoryItemVO item(Long id);

    /** collect：执行App业务及归属校验。 */
    void collect(Long id, AppInventoryDTO request);

    /** submit：执行App业务及归属校验。 */
    void submit(Long id);

    /** writable：执行App业务及归属校验。 */
    void writable(Long id);
}
