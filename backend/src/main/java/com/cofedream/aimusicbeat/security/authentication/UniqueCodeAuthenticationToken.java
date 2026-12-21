package com.cofedream.aimusicbeat.security.authentication;

import com.cofedream.aimusicbeat.security.enums.LoginAccountType;
import org.springframework.security.core.GrantedAuthority;

import java.io.Serial;
import java.util.Collection;

/**
 * Unique code authentication token
 *
 * @date 2025-05-09
 */
public class UniqueCodeAuthenticationToken extends LoginTypeAuthenticationToken {
    @Serial
    private static final long serialVersionUID = -4487492371198328975L;

    private String code;         // Verification code

    /**
     * Unauthenticated constructor
     */
    public UniqueCodeAuthenticationToken(LoginAccountType loginType, String principal, String code) {
        super(loginType, principal);
        this.code = code;
        setAuthenticated(false);
    }

    /**
     * Authenticated constructor
     */
    public UniqueCodeAuthenticationToken(LoginAccountType loginType, Object user, Collection<? extends GrantedAuthority> authorities) {
        super(loginType, user, authorities);
        this.code = null; // Clear verification code after authentication
        super.setAuthenticated(true);
    }

    @Override
    public String getCredentials() {
        return this.code;  // Return verification code credentials
    }

    // Security advice: prevent credential data serialization
    @Override
    public void eraseCredentials() {
        super.eraseCredentials();
        this.code = null;
    }
}
