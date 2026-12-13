package com.mockmatch.config;

import com.mockmatch.auth.AuthInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor authInterceptor;
    private final String[] webOrigins;

    public WebConfig(AuthInterceptor authInterceptor,
                     @Value("${mockmatch.web-origins:http://localhost:5173,http://127.0.0.1:5173}") String[] webOrigins) {
        this.authInterceptor = authInterceptor;
        this.webOrigins = webOrigins;
    }

    /** There's no Spring Security filter chain here; auth is enforced solely by this interceptor. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/auth/register", "/api/auth/logout");
    }

    /** The Vite dev server proxies /api, but allow direct calls from it as well. */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(webOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS");
    }
}
