package com.cofedream.aimusicbeat.security.userdetails;

import com.cofedream.aimusicbeat.security.enums.LoginAccountType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/**
 * Account user details service
 * @date 2025-06-17
 * @see org.springframework.security.core.userdetails.UserDetailsService
 */
public interface AccountUserDetailsService {
    UserDetails loadUserByAccount(LoginAccountType loginAccountType, String account) throws UsernameNotFoundException;
}
