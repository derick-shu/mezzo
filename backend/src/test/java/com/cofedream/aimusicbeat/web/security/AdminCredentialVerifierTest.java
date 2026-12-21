package com.cofedream.aimusicbeat.web.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminCredentialVerifierTest {

    @Test
    void acceptsOnlyConfiguredAdminCredentials() {
        AdminCredentialVerifier verifier = new AdminCredentialVerifier("configured-secret");

        assertTrue(verifier.matches("admin", "configured-secret"));
        assertFalse(verifier.matches("other", "configured-secret"));
        assertFalse(verifier.matches("admin", "incorrect"));
    }

    @Test
    void failsClosedWhenPasswordIsNotConfigured() {
        AdminCredentialVerifier verifier = new AdminCredentialVerifier("");

        assertFalse(verifier.matches("admin", "anything"));
    }
}
