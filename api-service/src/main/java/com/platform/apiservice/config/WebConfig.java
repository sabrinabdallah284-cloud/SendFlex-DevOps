package com.platform.apiservice.config;

import com.platform.apiservice.security.AdminTokenInterceptor;
import com.platform.apiservice.security.ApiKeyInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final ApiKeyInterceptor apiKeyInterceptor;
    private final AdminTokenInterceptor adminTokenInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        registry.addInterceptor(apiKeyInterceptor)
                .addPathPatterns("/v1/**");

        registry.addInterceptor(adminTokenInterceptor)
                .addPathPatterns("/admin/**");
    }
}
