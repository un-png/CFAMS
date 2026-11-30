package com.cfams.profile.service;

import com.cfams.profile.domain.dto.AppProfileDTO;
import com.cfams.profile.domain.vo.AppProfileVO;
import com.cfams.profile.domain.vo.AppTodosVO;

/** App端业务契约。 */
public interface AppProfileService {
    /** profile：执行App业务及归属校验。 */
    AppProfileVO profile();

    /** update：执行App业务及归属校验。 */
    void update(AppProfileDTO request);

    /** todos：执行App业务及归属校验。 */
    AppTodosVO todos();
}
