package com.cofedream.aimusicbeat.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * Filter configuration
 *
 */
@Configuration
public class FilterConfig {

	/**
	 * CORS configuration
	 */
	@Bean
	public CorsFilter corsFilter() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowCredentials(true);
		// Set allowed origin
		config.addAllowedOriginPattern("*");
		// Set allowed request headers
		config.addAllowedHeader("*");
		// Set allowed request methods
		config.addAllowedMethod("*");
		// Max age 1800 seconds
		config.setMaxAge(1800L);
		// Add mapping path to intercept all requests
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		// Return new CorsFilter
		return new CorsFilter(source);
	}

}
