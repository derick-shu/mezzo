package com.cofedream.aimusicbeat.web.config;

import com.cofedream.aimusicbeat.web.properties.ProjectProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves uploaded score pages and generated recognition previews. */
@Configuration
@RequiredArgsConstructor
public class StaticResourceConfig implements WebMvcConfigurer {
    private final ProjectProperties projectProperties;

    @Override
    public void addResourceHandlers(org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry registry) {
        String downloadLocation = java.nio.file.Path.of(projectProperties.getDownloadPath()).toUri().toString();
        if (!downloadLocation.endsWith("/")) downloadLocation += "/";
        registry.addResourceHandler("/download/**").addResourceLocations(downloadLocation, "classpath:/static/download/");
        registry.addResourceHandler("/console/**").addResourceLocations("classpath:/static/console/");
        registry.addResourceHandler("/console").addResourceLocations("classpath:/static/console/index.html");
    }
}
