package com.cfams.identity.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.cfams.common.core.domain.entity.SysUser;
import com.cfams.common.core.domain.model.LoginUser;
import com.cfams.common.core.redis.RedisCache;
import com.cfams.common.entity.*;
import com.cfams.common.exception.ServiceException;
import com.cfams.common.utils.SecurityUtils;
import com.cfams.framework.web.service.SysPermissionService;
import com.cfams.framework.web.service.TokenService;
import com.cfams.identity.domain.dto.AppBindDTO;
import com.cfams.identity.domain.dto.AppLoginDTO;
import com.cfams.identity.domain.vo.AppLoginVO;
import com.cfams.identity.mapper.AppIdentityMapper;
import com.cfams.identity.service.AppAuthService;
import com.cfams.identity.service.AppSessionService;
import com.cfams.system.service.ISysUserService;

import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** 可信微信code交换、一次性校园凭据消费、复用若依令牌。 */
@Service
public class AppAuthServiceImpl implements AppAuthService {
    @Autowired private AppIdentityMapper identity;
    @Autowired private AppSessionService session;
    @Autowired private ISysUserService users;
    @Autowired private com.cfams.framework.web.service.ClientAccessService clientAccessService;
    @Autowired private TokenService tokens;
    @Autowired private RedisCache redis;
    @Autowired private TransactionTemplate transaction;

    @Value("${campus.wechat.secret:${CFAMS_WECHAT_SECRET:}}")
    private String secret;

    private final HttpClient client =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** 执行login操作并遵守本人或任务归属约束。 */
    public AppLoginVO login(AppLoginDTO request) {
        String openid = exchange(request.getCode());
        CaWxBinding binding = identity.binding(session.appid(), openid);
        if (binding != null) {
            if (!"0".equals(binding.status)) throw new ServiceException("微信绑定已停用", 403);
            AppLoginVO out = token(binding.userId);
            identity.loginTime(binding.bindingId);
            return out;
        }
        String ticket = UUID.randomUUID().toString().replace("-", "");
        redis.setCacheObject("cfams:app:bind:" + ticket, openid, 5, TimeUnit.MINUTES);
        AppLoginVO out = new AppLoginVO();
        out.setBindRequired(true);
        out.setBindTicket(ticket);
        return out;
    }

    /** 执行bind操作并遵守本人或任务归属约束。 */
    public AppLoginVO bind(AppBindDTO request) {
        String key = "cfams:app:bind:" + request.getBindTicket();
        String openid = (String) redis.redisTemplate.opsForValue().getAndDelete(key);
        if (openid == null) throw new ServiceException("绑定会话已过期，请重新微信登录");
        Long userId =
                transaction.execute(
                        status -> {
                            CaPerson p = identity.lockPerson(request.getPersonNo());
                            String hash = hash(request.getCredential());
                            if (p == null
                                    || !"0".equals(p.status)
                                    || p.userId == null
                                    || p.bindTokenHash == null
                                    || !MessageDigest.isEqual(
                                            hash.getBytes(StandardCharsets.UTF_8),
                                            p.bindTokenHash.getBytes(StandardCharsets.UTF_8)))
                                throw new ServiceException("校园身份或一次性凭据核验失败");
                            activeUser(p.userId);
                            clientAccessService.requireAppLogin(p.userId);
                            if (identity.consume(p.personId, hash) != 1)
                                throw new ServiceException("绑定凭据无效、已使用或已过期");
                            CaWxBinding b = new CaWxBinding();
                            b.userId = p.userId;
                            b.appid = session.appid();
                            b.openid = openid;
                            identity.bind(b);
                            if (identity.bound(p.userId, session.appid()) != 1)
                                throw new ServiceException("校园部门、名册或绑定无效", 403);
                            return p.userId;
                        });
        redis.deleteObject(key);
        return token(userId);
    }

    private SysUser activeUser(Long id) {
        SysUser u = users.selectUserById(id);
        if (u == null || !"0".equals(u.getStatus()) || !"0".equals(u.getDelFlag()))
            throw new ServiceException("账号不存在或已停用", 403);
        return u;
    }

    private AppLoginVO token(Long id) {
        SysUser u = activeUser(id);
        clientAccessService.requireAppLogin(id);
        if (identity.bound(id, session.appid()) != 1)
            throw new ServiceException("校园名册、部门或绑定已停用", 403);
        AppLoginVO out = new AppLoginVO();
        LoginUser loginUser = new LoginUser(id, u.getDeptId(), u, clientAccessService.appPermissions(id));
        loginUser.setClientType(com.cfams.common.constant.ClientAccessConstants.APP);
        out.setToken(tokens.createToken(loginUser));
        return out;
    }

    /** 执行logout操作并遵守本人或任务归属约束。 */
    public void logout() {
        if (!com.cfams.common.constant.ClientAccessConstants.APP.equals(SecurityUtils.getLoginUser().getClientType())) {
            throw new ServiceException("请从对应端退出登录", 403);
        }
        tokens.delLoginUser(SecurityUtils.getLoginUser().getToken());
    }

    private String exchange(String code) {
        if (session.appid().isBlank() || secret.isBlank())
            throw new ServiceException("微信登录未配置：请配置campus.wechat.appid和secret");
        String url =
                "https://api.weixin.qq.com/sns/jscode2session?appid="
                        + encode(session.appid())
                        + "&secret="
                        + encode(secret)
                        + "&js_code="
                        + encode(code)
                        + "&grant_type=authorization_code";
        try {
            HttpResponse<String> response =
                    client.send(
                            HttpRequest.newBuilder(URI.create(url))
                                    .timeout(Duration.ofSeconds(10))
                                    .GET()
                                    .build(),
                            HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new ServiceException("微信身份服务暂不可用");
            JSONObject json = JSON.parseObject(response.body());
            if (json == null) throw new ServiceException("微信身份服务响应失败");
            String openid = json.getString("openid");
            if (json.getIntValue("errcode") != 0
                    || openid == null
                    || openid.isBlank()
                    || openid.length() > 128) throw new ServiceException("微信code无效或已过期，请重新登录");
            return openid;
        } catch (java.io.IOException | com.alibaba.fastjson2.JSONException e) {
            throw new ServiceException("微信身份服务响应失败");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("微信身份交换已中断");
        }
    }

    private static String encode(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8);
    }

    private static String hash(String v) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(v.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
