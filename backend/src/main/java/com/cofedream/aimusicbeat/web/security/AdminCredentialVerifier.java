package com.cofedream.aimusicbeat.web.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class AdminCredentialVerifier {
    private final String configuredPassword;

    public AdminCredentialVerifier(@Value("${wuxianpu.admin.password:}") String configuredPassword) {
        this.configuredPassword = configuredPassword == null ? "" : configuredPassword;
    }

    public boolean verify(String username, String password) {
        if (!"admin".equals(username) || password == null || configuredPassword.isBlank()) return false;
        return MessageDigest.isEqual(configuredPassword.getBytes(StandardCharsets.UTF_8), password.getBytes(StandardCharsets.UTF_8));
    }

    public boolean matches(String username, String password) { return verify(username, password); }
}
