package com.cfams.identity.config;

import com.cfams.identity.service.AppSessionService;

import jakarta.servlet.http.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

/** App业务入口实时停用检查，不依赖令牌内旧权限。 */
@Component
public class AppAccessInterceptor implements HandlerInterceptor, WebMvcConfigurer {
    @Autowired private AppSessionService session;

    @Override
    public boolean preHandle(
            HttpServletRequest request, HttpServletResponse response, Object handler) {
        session.requireBound();
        return true;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this)
                .addPathPatterns("/app/**")
                .excludePathPatterns("/app/auth/login", "/app/auth/bind", "/app/auth/logout");
    }
}
