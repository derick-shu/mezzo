package com.cofedream.aimusicbeat.security.handle;

import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.core.utils.JsonUtils;
import com.cofedream.aimusicbeat.core.utils.ServletUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;
import java.io.Serializable;

/**
 * Authentication failure handler that returns unauthorized
 * 
 * @author ruoyi
 */
public class AuthenticationEntryPointImpl implements AuthenticationEntryPoint, Serializable
{
    private static final long serialVersionUID = -8970718410437077606L;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
            throws IOException
    {
        int code = HttpStatus.UNAUTHORIZED.value();
        String msg = String.format("Request to access: %s, authentication failed, unable to access system resources",request.getRequestURI());
        ServletUtils.renderString(response, JsonUtils.toJson(R.fail(code, msg)));
    }
}
