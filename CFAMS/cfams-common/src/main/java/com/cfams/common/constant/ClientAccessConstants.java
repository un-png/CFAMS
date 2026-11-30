package com.cfams.common.constant;

/** 登录端来源与准入权限；端来源只能由服务端登录流程设置。 */
public final class ClientAccessConstants {
    public static final String PC = "PC";
    public static final String APP = "APP";
    public static final String PC_LOGIN = "campus:pc:login";
    public static final String APP_LOGIN = "campus:app:login";
    public static final String REPAIR_EXECUTE = "campus:repair:execute";
    public static final String INVENTORY_EXECUTE = "campus:inventory:execute";

    /** 禁止创建常量对象。 */
    private ClientAccessConstants() {
    }
}
