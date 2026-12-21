package com.cofedream.aimusicbeat.security.config;

import com.cofedream.aimusicbeat.redis.RedisCache;
import com.cofedream.aimusicbeat.security.filter.JwtAuthenticationTokenFilter;
import com.cofedream.aimusicbeat.security.handle.AuthenticationEntryPointImpl;
import com.cofedream.aimusicbeat.security.handle.LogoutSuccessHandlerImpl;
import com.cofedream.aimusicbeat.security.properties.PermitAllUrlProperties;
import com.cofedream.aimusicbeat.security.properties.TokenProperties;
import com.cofedream.aimusicbeat.security.service.TokenService;
import jakarta.annotation.Nullable;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.security.ConditionalOnDefaultWebSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

/**
 * Security authentication configuration
 * @date : 2024-05-29
 */
// @AutoConfiguration(after = SecurityPropertiesConfiguration.class)
@Configuration
@Order(SecurityAuthAutoConfiguration.ORDER)
@ConditionalOnDefaultWebSecurity
public class SecurityAuthAutoConfiguration {

    public static final int ORDER = SecurityPropertiesConfiguration.ORDER + 1;

    @Bean
    public PermitAllUrlProperties permitAllUrlProperties() {
        return new PermitAllUrlProperties();
    }

    /**
     * Strong hash encryption implementation
     */
    @Bean
    @ConditionalOnMissingBean(PasswordEncoder.class)
    public BCryptPasswordEncoder bCryptPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public TokenService tokenService(TokenProperties tokenProperties, RedisCache redisCache) {
        return new TokenService(tokenProperties, redisCache);
    }

    /**
     * Resolve inability to inject AuthenticationManager directly
     */
    @Bean
    public AuthenticationManager authenticationManagerBean(List<AuthenticationProvider> authenticationProviders) throws Exception {
        return new ProviderManager(authenticationProviders);
    }

    /**
     * anyRequest          |   Match all request paths
     * access              |   Accessible when Spring EL expression evaluates to true
     * anonymous           |   Anonymous access allowed
     * denyAll             |   User cannot access
     * fullyAuthenticated  |   Fully authenticated users can access (not remember-me auto-login)
     * hasAnyAuthority     |   If parameters are given (authorities), any of them grants access
     * hasAnyRole          |   If parameters are given (roles), any of them grants access
     * hasAuthority        |   If a parameter is given (authority), that authority grants access
     * hasIpAddress        |   If a parameter is given (IP address), access is allowed when the user IP matches
     * hasRole             |   If a parameter is given (role), that role grants access
     * permitAll           |   Users can access freely
     * rememberMe          |   Allow access for users logged in via remember-me
     * authenticated       |   Accessible after user login
     *
     * @param corsFilter CORS filter
     */
    @Bean
    public SecurityFilterChain configure(HttpSecurity httpSecurity,
                                         PermitAllUrlProperties permitAllUrlProperties,
                                         TokenService tokenService,
                                         @Nullable CorsFilter corsFilter) throws Exception {
        // URLs marked by annotation for anonymous access
        httpSecurity.authorizeHttpRequests(authorizeHttpRequests -> {
            permitAllUrlProperties.getUrls().forEach(url -> authorizeHttpRequests.requestMatchers(url).permitAll());
        });

        httpSecurity
            // CSRF disabled because session is not used
            .csrf(AbstractHttpConfigurer::disable)
            // Disable HTTP response headers
            .headers(header -> header.cacheControl(HeadersConfigurer.CacheControlConfig::disable))
            // Authentication failure handler
            .exceptionHandling(exceptionHandling -> exceptionHandling.authenticationEntryPoint(new AuthenticationEntryPointImpl()))
            // Token-based, so session is not needed
            .sessionManagement(sessionManagement -> sessionManagement.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Filter requests
            .authorizeHttpRequests(authorizeRequests -> {
                // Static resources, anonymous access allowed
                authorizeRequests
                    .requestMatchers("/error").permitAll()
                    .requestMatchers("/actuator/**").permitAll()
                    .requestMatchers("/admin/**", "/console/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/download/**", "/static/**", "/", "/profile/*").permitAll()
                    // All other requests require authentication
                    .anyRequest().authenticated();
            })
            .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::disable));
        // Add Logout filter
        httpSecurity.logout(logout -> logout.logoutUrl("/logout")
            .logoutSuccessHandler(new LogoutSuccessHandlerImpl(tokenService)));
        // Add JWT filter
        httpSecurity.addFilterBefore(new JwtAuthenticationTokenFilter(tokenService), UsernamePasswordAuthenticationFilter.class);
        // Add CORS filter
        if (corsFilter != null) {
            httpSecurity.addFilterBefore(corsFilter, JwtAuthenticationTokenFilter.class);
            httpSecurity.addFilterBefore(corsFilter, LogoutFilter.class);
        }
        return httpSecurity.build();
    }

}
