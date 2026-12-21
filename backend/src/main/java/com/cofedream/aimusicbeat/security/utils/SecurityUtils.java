package com.cofedream.aimusicbeat.security.utils;

import com.cofedream.aimusicbeat.core.exception.ServiceException;
import com.cofedream.aimusicbeat.core.utils.SpringUtils;
import com.cofedream.aimusicbeat.security.domain.LoginUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.function.Function;

/**
 * Security utility class
 *
 * @author ruoyi
 */
@SuppressWarnings("unchecked")
public class SecurityUtils {
    /**
     * Whether the user is logged in
     */
    public static boolean isLogin() {
        return !notLogin();
    }

    /**
     * Whether the user is not logged in
     */
    public static boolean notLogin() {
        return getAuthentication() == null || getAuthentication() instanceof AnonymousAuthenticationToken;
    }

    /**
     * User ID
     **/
    public static Long getUserId() {
        return getLoginUserOpt().map(LoginUser::getId).orElseThrow(() -> new ServiceException("Failed to get user ID", HttpStatus.UNAUTHORIZED));
    }

    /**
     * Get department ID
     **/
    public static Optional<Long> getDeptIdOpt() {
        return getLoginUserOpt().map(LoginUser::getDeptId);
    }

    /**
     * Get user account
     **/
    public static String getUsername() {
        return getLoginUserOpt().map(LoginUser::getUsername).orElseThrow(() -> new ServiceException("Failed to get user ID", HttpStatus.UNAUTHORIZED));
    }

    /**
     * Get user
     **/
    public static <T extends LoginUser> T getLoginUser() {
        return (T) getLoginUserOpt().orElseThrow(() -> new ServiceException("Failed to get user info", HttpStatus.UNAUTHORIZED));
    }

    /**
     * Get user
     **/
    public static <T extends LoginUser> Optional<T> getLoginUserOpt() {
        return Optional.ofNullable(getAuthentication())
            .map(Authentication::getPrincipal)
            .filter(LoginUser.class::isInstance)
            .map(obj -> ((T) obj));
    }

    /**
     * Get specified field of login user
     **/
    public static <T extends LoginUser, R> R getLoginUserField(Function<T, R> mapper) {
        return getLoginUserOpt().map(obj -> ((T) obj)).map(mapper).orElse(null);
    }

    /**
     * Get Authentication
     */
    public static Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * Generate BCryptPasswordEncoder password
     *
     * @param password Password
     * @return Encoded string
     */
    public static String encryptPassword(String password) {
        return SpringUtils.getBean(PasswordEncoder.class).encode(password);
    }

    /**
     * Check whether passwords match
     *
     * @param rawPassword     Raw password
     * @param encodedPassword Encoded password
     * @return Result
     */
    public static boolean matchesPassword(String rawPassword, String encodedPassword) {
        return SpringUtils.getBean(PasswordEncoder.class).matches(rawPassword, encodedPassword);
    }

}
