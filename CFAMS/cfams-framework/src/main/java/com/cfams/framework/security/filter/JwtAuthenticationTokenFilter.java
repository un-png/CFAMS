package com.cfams.framework.security.filter;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.cfams.common.core.domain.model.LoginUser;
import com.cfams.common.utils.SecurityUtils;
import com.cfams.common.utils.StringUtils;
import com.cfams.framework.web.service.TokenService;
import com.cfams.framework.web.service.ClientAccessService;
import com.cfams.common.exception.ServiceException;
import com.cfams.common.core.domain.AjaxResult;
import com.alibaba.fastjson2.JSON;

/**
 * token过滤器 验证token有效性
 * 
 * @author ruoyi
 */
@Component
public class JwtAuthenticationTokenFilter extends OncePerRequestFilter
{
    @Autowired
    private TokenService tokenService;

    @Autowired
    private ClientAccessService clientAccessService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException
    {
        String path = request.getServletPath();
        // 匿名登录入口忽略旧令牌，允许会话升级后或跨端重新登录。
        if ("/login".equals(path) || "/captchaImage".equals(path) || "/register".equals(path)
                || "/app/auth/login".equals(path) || "/app/auth/bind".equals(path)) {
            chain.doFilter(request, response);
            return;
        }
        LoginUser loginUser = tokenService.getLoginUser(request);
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNull(SecurityUtils.getAuthentication()))
        {
            try {
                clientAccessService.checkSession(loginUser, path);
            } catch (ServiceException error) {
                int code = error.getCode() == null ? 403 : error.getCode();
                response.setStatus(code);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(JSON.toJSONString(AjaxResult.error(code, error.getMessage())));
                return;
            }
            tokenService.verifyToken(loginUser);
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
            authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        }
        chain.doFilter(request, response);
    }
}
