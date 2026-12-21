package com.cofedream.aimusicbeat.core.config;

import com.cofedream.aimusicbeat.core.utils.JsonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.type.format.jackson.JacksonJsonFormatMapper;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Hibernate configuration
 * @date 2024-08-28
 */
@Configuration
@EnableJpaAuditing
public class HibernateJpaConfiguration {

	@Bean
	public HibernatePropertiesCustomizer jsonFormatMapper() {
		ObjectMapper objectMapper = JsonUtils.MAPPER.copy();
		return properties -> {
			properties.put(AvailableSettings.JSON_FORMAT_MAPPER, new JacksonJsonFormatMapper(objectMapper));
		};
	}
}
