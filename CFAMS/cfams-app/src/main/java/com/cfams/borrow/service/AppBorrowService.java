package com.cfams.borrow.service;

import com.cfams.borrow.domain.dto.AppBorrowDTO;
import com.cfams.borrow.domain.dto.AppBorrowQueryDTO;
import com.cfams.borrow.domain.dto.AppHandoverDTO;
import com.cfams.borrow.domain.vo.*;
import com.cfams.campus.domain.dto.AppQueryDTO;

import org.springframework.transaction.annotation.*;

import java.util.*;

/** App端业务契约。 */
public interface AppBorrowService {
    /** query：执行App业务及归属校验。 */
    AppBorrowQueryDTO query(AppQueryDTO request);

    /** remind：执行App业务及归属校验。 */
    void remind();

    /** list：执行App业务及归属校验。 */
    List<AppBorrowVO> list(AppBorrowQueryDTO q);

    /** detail：执行App业务及归属校验。 */
    AppBorrowVO detail(Long id);

    /** handovers：执行App业务及归属校验。 */
    List<AppHandoverVO> handovers(Long id);

    /** apply：执行App业务及归属校验。 */
    Long apply(AppBorrowDTO request);

    /** handover：执行App业务及归属校验。 */
    Long handover(Long id, AppHandoverDTO request, boolean pickup);
}
