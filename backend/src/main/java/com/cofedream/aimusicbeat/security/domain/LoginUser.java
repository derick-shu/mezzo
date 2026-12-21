package com.cofedream.aimusicbeat.security.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Collection;
import java.util.Collections;

/**
 * Login user identity and permissions
 */
@Data
public abstract class LoginUser implements UserDetails {

    @Serial
    private static final long serialVersionUID = 6462828171267520025L;
    /**
     * User ID
     */
    private Long id;

    /**
     * Department ID
     */
    private long deptId;

    /**
     * User unique identifier
     */
    private String token;
    /**
     * Username
     */
    private String username;
    /**
     * Password
     */
    private String password;

    /**
     * Login time
     */
    private Long loginTime;

    /**
     * Expiration time
     */
    private Long expireTime;

    /**
     * Login IP address
     */
    private String ipaddr;

    /**
     * Login location
     */
    private String loginLocation;

    /**
     * Browser type
     */
    private String browser;

    /**
     * Operating system
     */
    private String os;

    /**
     * Whether the account is non-expired; expired accounts cannot authenticate
     */
    @JsonIgnore
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * Whether the user is unlocked; locked users cannot authenticate
     *
     * @return
     */
    @JsonIgnore
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    /**
     * Whether the user's credentials (password) are non-expired; expired credentials prevent authentication
     *
     * @return
     */
    @JsonIgnore
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * Whether available; disabled users cannot authenticate
     *
     * @return
     */
    @JsonIgnore
    @Override
    public boolean isEnabled() {
        return true;
    }

    @JsonIgnore
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.emptySet();
    }

}
