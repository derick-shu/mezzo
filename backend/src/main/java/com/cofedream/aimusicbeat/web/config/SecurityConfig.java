package com.cofedream.aimusicbeat.web.config;

import com.cofedream.aimusicbeat.security.authentication.UniqueCodeAuthenticationProvider;
import com.cofedream.aimusicbeat.security.userdetails.AccountUserDetailsService;
import com.cofedream.aimusicbeat.web.domain.AppUser;
import com.cofedream.aimusicbeat.web.repository.AppUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Security configuration
 * @date : 2024-05-29
 */
@Configuration
public class SecurityConfig {

    @Bean
    public UniqueCodeAuthenticationProvider uniqueCodeAuthenticationProvider(AccountUserDetailsService accountUserDetailsService,
                                                                             AppUserRepository appUserRepository) {
        return new UniqueCodeAuthenticationProvider(accountUserDetailsService)
            .createUserOnNotFound(authentication -> {
                AppUser entity = new AppUser();
                entity.setDeviceCode((String) authentication.getCredentials());
                entity.setNickname(authentication.getPrincipal() + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss")));
                // entity.setCreateTime(new Date());
                // entity.setId(0L);
                appUserRepository.save(entity);
            });
    }

}
