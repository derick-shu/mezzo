package com.cofedream.aimusicbeat.security.authentication;

import com.cofedream.aimusicbeat.security.enums.LoginAccountType;
import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.io.Serial;
import java.util.Collection;

/**
 * Login type authentication token
 * @date 2025-06-17
 */
public abstract class LoginTypeAuthenticationToken extends AbstractAuthenticationToken {

    @Serial
    private static final long serialVersionUID = -4439290662970628612L;

    @Getter
    private final LoginAccountType loginAccountType;
    private final Object principal;  // Phone number/email

    public LoginTypeAuthenticationToken(LoginAccountType loginAccountType, Object principal) {
        super(null);
        this.loginAccountType = loginAccountType;
        this.principal = principal;
    }

    /**
     * Creates a token with the supplied array of authorities.
     *
     * @param authorities the collection of <tt>GrantedAuthority</tt>s for the principal
     *                    represented by this authentication object.
     */
    public LoginTypeAuthenticationToken(LoginAccountType loginAccountType, Object principal, Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.loginAccountType = loginAccountType;
        this.principal = principal;
    }

    @Override
    public Object getPrincipal() {
        return this.principal; // Return phone number/email or UserDetails
    }

    @Override
    public Object getDetails() {
        // Recommend setting WebAuthenticationDetails via a filter
        return super.getDetails();
    }
}
