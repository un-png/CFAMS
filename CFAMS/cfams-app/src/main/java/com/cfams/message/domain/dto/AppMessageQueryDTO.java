package com.cfams.message.domain.dto;

import lombok.Getter;
import lombok.Setter;

/** App内部查询条件；归属字段由服务端填充。 */
@Getter
@Setter
public class AppMessageQueryDTO {
    private String keyword;
    private String status;

    /** 规范化搜索关键字。 */
    public void normalizeKeyword() {
        if (keyword != null) keyword = keyword.trim();
    }
}
