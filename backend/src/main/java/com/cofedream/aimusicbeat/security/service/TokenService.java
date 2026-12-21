package com.cofedream.aimusicbeat.security.service;

import com.cofedream.aimusicbeat.redis.RedisCache;
import com.cofedream.aimusicbeat.security.domain.LoginUser;
import com.cofedream.aimusicbeat.security.properties.TokenProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Token validation handling
 */
@RequiredArgsConstructor
public class TokenService {
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    protected static final long MILLIS_SECOND = 1000;

    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    private static final Long MILLIS_MINUTE_TEN = 20 * 60 * 1000L;

    private final TokenProperties tokenProperties;
    private final RedisCache redisCache;

    /**
     * User ID
     */
    public static final String JWT_USERID = "userid";

    /**
     * Token prefix
     */
    public static final String TOKEN_PREFIX = "Bearer ";
    /**
     * Login user redis key
     */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";

    /**
     * Get user identity info
     *
     * @return User info
     */
    public LoginUser getLoginUser(HttpServletRequest request) {
        // Get token carried by the request
        String token = getToken(request);
        if (StringUtils.isBlank(token)) {
            return null;
        }
        try {
            Claims claims = parseToken(token);
            // Parse corresponding permissions and user info
            String userKey = getTokenKey(claims.getId());
            LoginUser user = redisCache.getCacheObject(userKey);
            return user;
        } catch (Exception e) {
            log.error("Failed to get user info '{}'", e.getMessage());
            return null;
        }
    }

    /**
     * Set user identity info
     */
    public void setLoginUser(LoginUser loginUser) {
        if (loginUser != null && StringUtils.isNotEmpty(loginUser.getToken())) {
            refreshToken(loginUser);
        }
    }

    /**
     * Delete user identity info
     */
    public void delLoginUser(String token) {
        if (StringUtils.isNotEmpty(token)) {
            String userKey = getTokenKey(token);
            redisCache.deleteObject(userKey);
        }
    }

    /**
     * Create token
     *
     * @param loginUser User info
     * @return token
     */
    public String createToken(LoginUser loginUser) {
        String token = UUID.randomUUID().toString();
        loginUser.setToken(token);
        refreshToken(loginUser);

        return createToken(loginUser, token);
    }

    /**
     * Validate token expiry; auto-refresh cache when less than 20 minutes remain
     *
     * @param loginUser
     * @return token
     */
    public void verifyToken(LoginUser loginUser) {
        long expireTime = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireTime - currentTime <= MILLIS_MINUTE_TEN) {
            refreshToken(loginUser);
        }
    }

    /**
     * Refresh token expiry
     *
     * @param loginUser Login info
     */
    public void refreshToken(LoginUser loginUser) {
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + tokenProperties.getExpireTime() * MILLIS_MINUTE);
        // Cache loginUser by uuid
        String userKey = getTokenKey(loginUser.getToken());
        redisCache.setCacheObject(userKey, loginUser, tokenProperties.getExpireTime(), TimeUnit.MINUTES);
    }

    /**
     * Generate token from claims
     *
     * @return token
     */
    private String createToken(LoginUser loginUser, String token) {
        Date issueAt = new Date();
        return Jwts.builder()
                .claims()
                .id(token)
                .subject(loginUser.getUsername())
                // .expiration(DateUtils.addMinutes(issueAt, tokenProperties.getExpireTime())) // Expiration time
                .issuedAt(issueAt)
                .add(JWT_USERID, loginUser.getId())
                // .add("roles", loginUser.getRoles().stream().map(RoleGrantedAuthority::getAuthority)
                // 		.filter(StringUtils::isNotBlank)
                // 		.collect(Collectors.toSet()))
                // .add("permissions", loginUser.getPermissions().stream().map(PermissionGrantedAuthority::getAuthority)
                // 		.filter(StringUtils::isNotBlank)
                // 		.collect(Collectors.toSet()))
                .and()
                .signWith(tokenProperties.getSecret(), Jwts.SIG.HS512)
                .compact();
    }

    /**
     * Get claims from token
     *
     * @param token token
     * @return Claims
     */
    private Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(tokenProperties.getSecret())
                    // .requireExpiration(new Date()) // Validate expiration time
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            log.error("Token parse error, token:{}", token);
            throw new RuntimeException(e);
        }
    }

    /**
     * Get username from token
     *
     * @param token token
     * @return Username
     */
    public String getUsernameFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * Get request token
     *
     * @param request
     * @return token
     */
    private String getToken(HttpServletRequest request) {
        String token = request.getHeader(tokenProperties.getHeader());
        if (StringUtils.isNotEmpty(token) && token.startsWith(TOKEN_PREFIX)) {
            token = token.replace(TOKEN_PREFIX, "");
        }
        return token;
    }

    private String getTokenKey(String uuid) {
        return LOGIN_TOKEN_KEY + uuid;
    }
}
