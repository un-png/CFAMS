package com.cfams.identity.service;

import com.cfams.common.entity.*;
import com.cfams.identity.domain.dto.AppBindDTO;
import com.cfams.identity.domain.dto.AppLoginDTO;
import com.cfams.identity.domain.vo.AppLoginVO;

import org.springframework.beans.factory.annotation.*;

import java.net.http.*;
import java.util.*;

/** App端业务契约。 */
public interface AppAuthService {
    /** login：执行App业务及归属校验。 */
    AppLoginVO login(AppLoginDTO request);

    /** bind：执行App业务及归属校验。 */
    AppLoginVO bind(AppBindDTO request);

    /** logout：执行App业务及归属校验。 */
    void logout();
}
