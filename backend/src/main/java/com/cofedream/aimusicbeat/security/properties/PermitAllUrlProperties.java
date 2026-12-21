package com.cofedream.aimusicbeat.security.properties;

import jakarta.annotation.security.PermitAll;
import lombok.Getter;
import org.apache.commons.lang3.RegExUtils;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.condition.PathPatternsRequestCondition;
import org.springframework.web.servlet.mvc.condition.PatternsRequestCondition;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Configure URLs allowed for anonymous access via PermitAll annotation
 *
 * @author ruoyi
 */
public class PermitAllUrlProperties implements InitializingBean, ApplicationContextAware {
    private static final Pattern PATTERN = Pattern.compile("\\{(.*?)\\}");
    private static final String ASTERISK = "*";

    private ApplicationContext applicationContext;

    @Getter
    private final List<String> urls = new ArrayList<>();


    @Override
    public void afterPropertiesSet() {
        RequestMappingHandlerMapping mapping = applicationContext.getBean("requestMappingHandlerMapping",RequestMappingHandlerMapping.class);
        Map<RequestMappingInfo, HandlerMethod> map = mapping.getHandlerMethods();

        map.keySet().forEach(info -> {
            HandlerMethod handlerMethod = map.get(info);

            // Get method-level annotation and replace path variables with *
            PermitAll method = AnnotationUtils.findAnnotation(handlerMethod.getMethod(), PermitAll.class);
            if (method != null) {
                Optional.ofNullable(info.getPatternsCondition())
                        .map(PatternsRequestCondition::getPatterns)
                        .ifPresent(patterns -> patterns.forEach(url -> urls.add(RegExUtils.replaceAll(url, PATTERN, ASTERISK))));
                Optional.ofNullable(info.getPathPatternsCondition())
                        .map(PathPatternsRequestCondition::getPatterns)
                        .ifPresent(patterns -> patterns.forEach(url -> urls.add(RegExUtils.replaceAll(url.getPatternString(), PATTERN, ASTERISK))));
            }

            // Get class-level annotation and replace path variables with *
            PermitAll controller = AnnotationUtils.findAnnotation(handlerMethod.getBeanType(), PermitAll.class);
            if (controller != null) {
                Optional.ofNullable(info.getPathPatternsCondition())
                        .map(PathPatternsRequestCondition::getPatterns)
                        .ifPresent(patterns -> patterns.forEach(url -> urls.add(RegExUtils.replaceAll(url.getPatternString(), PATTERN, ASTERISK))));
                Optional.ofNullable(info.getPatternsCondition())
                        .map(ignore -> info.getPatternsCondition())
                        .map(PatternsRequestCondition::getPatterns)
                        .ifPresent(patterns -> patterns.forEach(url -> urls.add(RegExUtils.replaceAll(url, PATTERN, ASTERISK))));
            }
        });
    }

    @Override
    public void setApplicationContext(ApplicationContext context) throws BeansException {
        this.applicationContext = context;
    }

}
