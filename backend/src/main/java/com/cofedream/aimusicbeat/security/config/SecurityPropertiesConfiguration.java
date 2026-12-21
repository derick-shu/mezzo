package com.cofedream.aimusicbeat.security.config;

import com.cofedream.aimusicbeat.security.properties.TokenProperties;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

/**
 * Configuration class auto-loading
 * @date 2024-11-27
 */
@Order(SecurityPropertiesConfiguration.ORDER)
@Configuration
public class SecurityPropertiesConfiguration {

    public static final int ORDER = 0;

    @Bean
    @ConditionalOnProperty(value = "token.enable", havingValue = "true")
    public TokenProperties tokenProperties() {
        return new TokenProperties();
    }

}
