package com.cfams.identity.service;

import java.util.Set;

/** App端业务契约。 */
public interface AppSessionService {
    /** requireBound：执行App业务及归属校验。 */
    Long requireBound();

    /** taskPermission：执行App业务及归属校验。 */
    void taskPermission(String permission);

    /** permissions：执行App业务及归属校验。 */
    Set<String> permissions();

    /** appid：执行App业务及归属校验。 */
    String appid();
}
