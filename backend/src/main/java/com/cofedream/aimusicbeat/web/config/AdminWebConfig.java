package com.cofedream.aimusicbeat.web.config;

import com.cofedream.aimusicbeat.web.security.AdminSessionInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class AdminWebConfig implements WebMvcConfigurer {

    private final AdminSessionInterceptor adminSessionInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminSessionInterceptor).addPathPatterns("/admin/**");
        registry.addInterceptor(adminSessionInterceptor).addPathPatterns("/console/**").excludePathPatterns("/console/assets/**", "/console", "/console/", "/console/index.html", "/console/assets/**", "/console/*.js", "/console/*.css", "/console/*.mp3", "/console/*.svg", "/console/*.ico");
    }
}
