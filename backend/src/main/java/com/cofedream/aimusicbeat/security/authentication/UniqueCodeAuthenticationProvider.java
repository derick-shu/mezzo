package com.cofedream.aimusicbeat.security.authentication;

import com.cofedream.aimusicbeat.security.userdetails.AccountUserDetailsService;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Collections;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Verification code authentication provider
 *
 * @date 2025-05-09
 */
@Setter
@Accessors(fluent = true, chain = true)
@RequiredArgsConstructor
public class UniqueCodeAuthenticationProvider implements AuthenticationProvider {

    private final AccountUserDetailsService userDetailsService;
    //
    private BiConsumer<Authentication, UserDetails> onAuthenticationSuccess;
    private Consumer<Authentication> createUserOnNotFound;

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        UniqueCodeAuthenticationToken token = (UniqueCodeAuthenticationToken) authentication;
        String code = token.getCredentials();
        // Load user (requires custom UserDetailsService implementation)
        UserDetails user;
        try {
            user = userDetailsService.loadUserByAccount(token.getLoginAccountType(), code);
            // Login success callback
            if (onAuthenticationSuccess != null) {
                onAuthenticationSuccess.accept(authentication, user);
            }
        } catch (UsernameNotFoundException e) {
            // If user does not exist, create a new user, then load the user again
            if (createUserOnNotFound != null) {
                createUserOnNotFound.accept(authentication);
                user = userDetailsService.loadUserByAccount(token.getLoginAccountType(), code);
            } else {
                throw e;
            }
        }
        return new UniqueCodeAuthenticationToken(token.getLoginAccountType(), user, Collections.emptyList());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UniqueCodeAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
