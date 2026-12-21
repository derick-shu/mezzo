package com.cofedream.aimusicbeat.web.service;

import com.cofedream.aimusicbeat.security.enums.LoginAccountType;
import com.cofedream.aimusicbeat.security.userdetails.AccountUserDetailsService;
import com.cofedream.aimusicbeat.web.domain.AppUser;
import com.cofedream.aimusicbeat.web.mapstruct.AppUserMapstruct;
import com.cofedream.aimusicbeat.web.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * @date 2025-06-20
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AppUserDetailsService implements AccountUserDetailsService {
    private final AppUserRepository appUserRepository;
    private final AppUserMapstruct appUserMapstruct;

    @Override
    public UserDetails loadUserByAccount(LoginAccountType loginAccountType, String account) throws UsernameNotFoundException {
        AppUser appUser = appUserRepository.findFirstByDeviceCode(account);
        if (appUser == null) {
            log.info("Login user: {} does not exist.", account);
            throw new UsernameNotFoundException("Account `%s` not found".formatted(account));
        }
        return appUserMapstruct.toAppLoginUser(appUser);
    }
}
