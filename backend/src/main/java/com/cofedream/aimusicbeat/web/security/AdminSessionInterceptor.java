package com.cofedream.aimusicbeat.web.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class AdminSessionInterceptor implements HandlerInterceptor {

    public static final String ADMIN_SESSION_ATTRIBUTE = "ADMIN_SESSION_ATTRIBUTE";
    public static final String CSRF_SESSION_ATTRIBUTE = "ADMIN_CSRF_TOKEN";
    public static final String CSRF_HEADER = "X-Admin-CSRF";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (("POST".equalsIgnoreCase(request.getMethod()) || "GET".equalsIgnoreCase(request.getMethod()))
            && "/admin/session".equals(request.getServletPath())) {
            return true;
        }

        HttpSession session = request.getSession(false);
        if (session == null || !Boolean.TRUE.equals(session.getAttribute(ADMIN_SESSION_ATTRIBUTE))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        if (requiresCsrf(request.getMethod())) {
            Object expected = session.getAttribute(CSRF_SESSION_ATTRIBUTE);
            String provided = request.getHeader(CSRF_HEADER);
            if (!(expected instanceof String expectedToken) || provided == null
                || !MessageDigest.isEqual(expectedToken.getBytes(StandardCharsets.UTF_8), provided.getBytes(StandardCharsets.UTF_8))) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return false;
            }
        }
        return true;
    }

    private boolean requiresCsrf(String method) {
        return !"GET".equalsIgnoreCase(method)
            && !"HEAD".equalsIgnoreCase(method)
            && !"OPTIONS".equalsIgnoreCase(method)
            && !"TRACE".equalsIgnoreCase(method);
    }
}
