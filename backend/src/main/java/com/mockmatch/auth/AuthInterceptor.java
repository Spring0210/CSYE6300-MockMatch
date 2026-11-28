package com.mockmatch.auth;

import com.mockmatch.common.ApiException;
import com.mockmatch.user.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Requires "Authorization: Bearer &lt;token&gt;" on every /api/** call except login and register. */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final AuthService auth;

    public AuthInterceptor(AuthService auth) {
        this.auth = auth;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw ApiException.unauthorized("Please log in");
        }
        User user = auth.authenticate(header.substring(7).trim());
        if (request.getRequestURI().startsWith("/api/admin") && !user.isAdmin()) {
            throw ApiException.forbidden("Administrators only");
        }
        request.setAttribute(CurrentUser.ATTRIBUTE, new CurrentUser(user.getId(), user.getRole()));
        return true;
    }
}
