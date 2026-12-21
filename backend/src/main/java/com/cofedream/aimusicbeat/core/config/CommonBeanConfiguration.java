package com.cofedream.aimusicbeat.core.config;

import com.cofedream.aimusicbeat.core.utils.SpringUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Custom bean configuration
 * @date 2024-08-29
 */
@Configuration
public class CommonBeanConfiguration {
	@Bean
	public SpringUtils springUtils() {
		return new SpringUtils();
	}

}
