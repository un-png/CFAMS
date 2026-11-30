package com.cfams.profile.domain.vo;

import lombok.Getter;
import lombok.Setter;

/** AppTodos响应数据。 */
@Getter
@Setter
public class AppTodosVO {
    /** 本人未结束借用数。 */
    private long borrowCount;

    /** 本人待执行维修数。 */
    private long repairCount;

    /** 本人待采集任务数。 */
    private long inventoryCount;

    /** 本人未读消息数。 */
    private long unreadCount;
}
