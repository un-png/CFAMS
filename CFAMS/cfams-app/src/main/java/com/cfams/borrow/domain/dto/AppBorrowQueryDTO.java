package com.cfams.borrow.domain.dto;

import lombok.Getter;
import lombok.Setter;

/** App内部查询条件；归属字段由服务端填充。 */
@Getter
@Setter
public class AppBorrowQueryDTO {
    private Long borrowId;
    private Long selfUserId;
    private String keyword;
    private String status;
    private int remindHours = 24;

    /** 规范化搜索关键字。 */
    public void normalizeKeyword() {
        if (keyword != null) keyword = keyword.trim();
    }
}
