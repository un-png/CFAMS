package com.cfams.framework.security;

import com.alibaba.fastjson2.JSON;
import com.cfams.common.constant.ClientAccessConstants;
import com.cfams.common.core.domain.entity.SysUser;
import com.cfams.common.core.domain.model.LoginUser;
import com.cfams.common.exception.ServiceException;
import com.cfams.framework.security.filter.JwtAuthenticationTokenFilter;
import com.cfams.framework.web.service.ClientAccessService;
import com.cfams.framework.web.service.TokenService;
import com.cfams.system.mapper.SysClientAccessMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.security.core.context.SecurityContextHolder;

/** 不连接数据库或Redis的两端会话、即时撤权及过滤器拒绝回归。 */
public class ClientAccessChecks {
    private static int checks;
    private static boolean enabled = true;
    private static List<String> grants = new ArrayList<>();

    /** 验证端来源不可互用、普通/维修角色边界、旧会话拒绝与账号停用。 */
    public static void main(String[] args) throws Exception {
        SysClientAccessMapper mapper = (SysClientAccessMapper) Proxy.newProxyInstance(
                ClientAccessChecks.class.getClassLoader(), new Class<?>[] {SysClientAccessMapper.class},
                (proxy, method, values) -> {
                    if ("activeUser".equals(method.getName())) return enabled ? 1 : 0;
                    if ("activePermissions".equals(method.getName())) return new ArrayList<>(grants);
                    throw new AssertionError(method.getName());
                });
        ClientAccessService service = new ClientAccessService();
        inject(service, "sysClientAccessMapper", mapper);
        grants = Arrays.asList(ClientAccessConstants.APP_LOGIN);
        service.requireAppLogin(20L);
        checks++;
        denied(() -> service.requirePcLogin(20L), 403);
        service.checkSession(login(20L, "APP"), "/app/profile");
        checks++;
        denied(() -> service.checkSession(login(20L, "APP"), "/getInfo"), 403);
        denied(() -> service.checkSession(login(20L, "APP"), "/system/user/list"), 403);
        denied(() -> service.checkSession(login(20L, "APP"), "/campus/assets/list"), 403);
        denied(() -> service.checkSession(login(20L, "PC"), "/app/profile"), 403);
        denied(() -> service.checkSession(login(20L, "OTHER"), "/getInfo"), 403);
        denied(() -> service.checkSession(login(20L, null), "/getInfo"), 401);
        grants = Arrays.asList(ClientAccessConstants.APP_LOGIN, ClientAccessConstants.REPAIR_EXECUTE);
        check(!service.appPermissions(20L).contains(ClientAccessConstants.REPAIR_EXECUTE), "Legacy role grant must not determine App business");
        denied(() -> service.requirePcLogin(20L), 403);
        grants = Arrays.asList(ClientAccessConstants.PC_LOGIN, "campus:assets:list");
        LoginUser pc = login(20L, "PC");
        service.checkSession(pc, "/campus/assets/list");
        check(pc.getPermissions().contains("campus:assets:list"), "PC permissions not refreshed");
        denied(() -> service.requireAppLogin(20L), 403);
        grants = Arrays.asList(ClientAccessConstants.PC_LOGIN, ClientAccessConstants.APP_LOGIN,
                ClientAccessConstants.REPAIR_EXECUTE, "system:user:add", "*:*:*");
        check(!service.appPermissions(20L).contains("*:*:*")
                && !service.appPermissions(20L).contains("system:user:add")
                && !service.appPermissions(20L).contains(ClientAccessConstants.PC_LOGIN), "PC grant leaked to App");
        grants = Collections.singletonList(ClientAccessConstants.APP_LOGIN);
        denied(() -> service.checkSession(pc, "/getInfo"), 403);
        check(!service.appPermissions(20L).contains(ClientAccessConstants.REPAIR_EXECUTE), "Revoked task grant remained");
        grants = Collections.emptyList();
        denied(() -> service.checkSession(login(20L, "APP"), "/app/profile"), 403);
        service.checkSession(login(20L, "APP"), "/app/auth/logout");
        checks++;
        denied(() -> service.checkSession(login(20L, "PC"), "/app/auth/logout"), 403);
        service.requirePcLogin(1L);
        checks++;
        denied(() -> service.requireAppLogin(1L), 403);
        enabled = false;
        denied(() -> service.requirePcLogin(1L), 401);
        denied(() -> service.checkSession(login(20L, "APP"), "/app/profile"), 401);
        enabled = true;
        LoginUser app = login(20L, "APP");
        LoginUser restored = JSON.parseObject(JSON.toJSONString(app), LoginUser.class);
        check("APP".equals(restored.getClientType()), "Session serialization lost terminal source");
        deniedTokenWithoutSource();
        filterChecks(service);
        logoutRejectsApp();
        System.out.println("Client access checks passed: " + checks + "; no database/Redis writes.");
    }

    /** PC退出入口在Spring LogoutFilter中提前执行，也必须拒绝App会话。 */
    private static void logoutRejectsApp() throws Exception {
        com.cfams.framework.security.handle.LogoutSuccessHandlerImpl handler =
                new com.cfams.framework.security.handle.LogoutSuccessHandlerImpl();
        inject(handler, "tokenService", new TokenService() {
            /** 返回App会话，验证不会删除它或进入PC退出日志。 */
            @Override public LoginUser getLoginUser(HttpServletRequest request) {
                return login(20L, "APP");
            }
            /** 跨端退出不得删除会话。 */
            @Override public void delLoginUser(String token) {
                throw new AssertionError("Cross-terminal logout deleted a session");
            }
        });
        AtomicInteger status = new AtomicInteger(200);
        StringWriter output = new StringWriter();
        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                ClientAccessChecks.class.getClassLoader(), new Class<?>[] {HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("setStatus".equals(method.getName())) status.set((Integer) args[0]);
                    if ("getWriter".equals(method.getName())) return new PrintWriter(output);
                    return null;
                });
        handler.onLogoutSuccess(null, response, null);
        check(status.get() == 403, "PC logout accepted App session");
        check(JSON.parseObject(output.toString()).getInteger("code") == 403, "Logout rejection lost JSON status");
    }

    /** 使用真实过滤器分支验证跨端拒绝、登录豁免和正常请求认证。 */
    private static void filterChecks(ClientAccessService service) throws Exception {
        ExposedFilter filter = new ExposedFilter();
        final LoginUser[] session = {login(20L, "APP")};
        AtomicInteger renewals = new AtomicInteger();
        TokenService tokens = new TokenService() {
            /** 直接提供测试会话，不访问Redis。 */
            @Override public LoginUser getLoginUser(HttpServletRequest request) { return session[0]; }
            /** 记录仅合法请求可续期。 */
            @Override public void verifyToken(LoginUser user) { renewals.incrementAndGet(); }
        };
        inject(filter, "tokenService", tokens);
        inject(filter, "clientAccessService", service);
        grants = Arrays.asList(ClientAccessConstants.APP_LOGIN, ClientAccessConstants.PC_LOGIN);
        request(filter, "/getInfo", 403, false);
        request(filter, "/app/profile", 200, true);
        session[0] = login(20L, "PC");
        request(filter, "/app/profile", 403, false);
        request(filter, "/getInfo", 200, true);
        grants = Collections.emptyList();
        request(filter, "/getInfo", 403, false);
        session[0] = login(20L, null);
        request(filter, "/getInfo", 401, false);
        request(filter, "/login", 200, true);
        request(filter, "/app/auth/login", 200, true);
        request(filter, "/app/auth/bind", 200, true);
        check(renewals.get() == 2, "Rejected or anonymous request renewed token");
    }

    /** 发送模拟Servlet请求，核对HTTP状态和是否放行到控制器链。 */
    private static void request(ExposedFilter filter, String path, int expected, boolean allowed) throws Exception {
        SecurityContextHolder.clearContext();
        AtomicInteger status = new AtomicInteger(200);
        AtomicInteger downstream = new AtomicInteger();
        StringWriter output = new StringWriter();
        HttpServletRequest request = (HttpServletRequest) Proxy.newProxyInstance(
                ClientAccessChecks.class.getClassLoader(), new Class<?>[] {HttpServletRequest.class},
                (proxy, method, args) -> "getServletPath".equals(method.getName()) ? path : null);
        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                ClientAccessChecks.class.getClassLoader(), new Class<?>[] {HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("setStatus".equals(method.getName())) status.set((Integer) args[0]);
                    if ("getWriter".equals(method.getName())) return new PrintWriter(output);
                    return null;
                });
        FilterChain chain = (req, res) -> downstream.incrementAndGet();
        try {
            filter.invoke(request, response, chain);
            check(status.get() == expected, "Wrong HTTP status for " + path);
            check((downstream.get() == 1) == allowed, "Unexpected filter bypass: " + path);
            if (!allowed) check(JSON.parseObject(output.toString()).getInteger("code") == expected, "Wrong JSON error code");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /** 没有端来源的对象不能签发新令牌。 */
    private static void deniedTokenWithoutSource() {
        try {
            new TokenService().createToken(login(20L, null));
            throw new AssertionError("Token without source was accepted");
        } catch (IllegalArgumentException expected) {
            checks++;
        }
    }

    /** 构建测试会话，权限故意设置旧值以验证实时更新。 */
    private static LoginUser login(Long id, String client) {
        SysUser user = new SysUser();
        user.setUserId(id);
        user.setUserName("test");
        LoginUser login = new LoginUser(id, 103L, user, new HashSet<>(Arrays.asList("stale:permission")));
        login.setClientType(client);
        return login;
    }

    /** 验证拒绝请求携带预期业务状态码。 */
    private static void denied(Runnable action, int code) {
        try {
            action.run();
            throw new AssertionError("Request should be denied");
        } catch (ServiceException expected) {
            check(expected.getCode() == code, "Wrong rejection code");
        }
    }

    /** 为测试对象注入字段，兼容继承的过滤器字段。 */
    private static void inject(Object bean, String name, Object value) throws Exception {
        Class<?> type = bean.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(bean, value);
                return;
            } catch (NoSuchFieldException absent) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    /** 累计检查，失败时停止执行。 */
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    /** 仅供测试调用真实过滤逻辑。 */
    private static class ExposedFilter extends JwtAuthenticationTokenFilter {
        /** 暴露过滤入口以避免启动Web容器。 */
        public void invoke(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws Exception {
            doFilterInternal(request, response, chain);
        }
    }
}
