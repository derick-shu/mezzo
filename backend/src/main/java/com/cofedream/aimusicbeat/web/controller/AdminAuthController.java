package com.cofedream.aimusicbeat.web.controller;

import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.web.security.AdminCredentialVerifier;
import com.cofedream.aimusicbeat.web.security.AdminSessionInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/admin/session")
@RequiredArgsConstructor
public class AdminAuthController {
    private final AdminCredentialVerifier verifier;

    @PostMapping
    public ResponseEntity<R<SessionInfo>> login(@RequestBody LoginRequest body, HttpServletRequest request) {
        if (body == null || !verifier.verify(body.username(), body.password())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(R.fail(401, "Invalid credentials"));
        }
        HttpSession prior = request.getSession(false);
        if (prior != null) prior.invalidate();
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(1800);
        session.setAttribute(AdminSessionInterceptor.ADMIN_SESSION_ATTRIBUTE, true);
        String csrf = UUID.randomUUID().toString();
        session.setAttribute(AdminSessionInterceptor.CSRF_SESSION_ATTRIBUTE, csrf);
        return ResponseEntity.ok(R.ok(new SessionInfo("admin", csrf)));
    }

    @GetMapping
    public ResponseEntity<R<SessionInfo>> current(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !Boolean.TRUE.equals(session.getAttribute(AdminSessionInterceptor.ADMIN_SESSION_ATTRIBUTE))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(R.fail(401, "Admin login required"));
        }
        return ResponseEntity.ok(R.ok(new SessionInfo("admin", (String) session.getAttribute(AdminSessionInterceptor.CSRF_SESSION_ATTRIBUTE))));
    }

    @DeleteMapping
    public R<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return R.ok();
    }

    public record LoginRequest(String username, String password) {}
    public record SessionInfo(String username, String csrfToken) {}
}
