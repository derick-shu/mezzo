package com.cofedream.aimusicbeat.security.handle;

import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.core.utils.JsonUtils;
import com.cofedream.aimusicbeat.core.utils.ServletUtils;
import com.cofedream.aimusicbeat.security.domain.LoginUser;
import com.cofedream.aimusicbeat.security.service.TokenService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import java.io.IOException;

/**
 * Custom logout handler that returns success
 *
 * @author ruoyi
 */
@RequiredArgsConstructor
public class LogoutSuccessHandlerImpl implements LogoutSuccessHandler {
    private final TokenService tokenService;

    /**
     * Logout handling
     *
     * @return
     */
    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        LoginUser loginUser = tokenService.getLoginUser(request);
        if (loginUser != null) {
            String username = loginUser.getUsername();
            // Delete user cache record
            tokenService.delLoginUser(loginUser.getToken());
        }
        ServletUtils.renderString(response, JsonUtils.toJson(R.ok(null, "Logout successful")));
    }
}
