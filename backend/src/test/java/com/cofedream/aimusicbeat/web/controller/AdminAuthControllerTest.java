package com.cofedream.aimusicbeat.web.controller;

import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.web.security.AdminCredentialVerifier;
import com.cofedream.aimusicbeat.web.security.AdminSessionInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminAuthControllerTest {

    @Test
    void successfulLoginCreatesAdminSessionAndCsrfToken() {
        AdminAuthController controller = new AdminAuthController(new AdminCredentialVerifier("test-secret"));
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<R<AdminAuthController.SessionInfo>> response = controller.login(
            new AdminAuthController.LoginRequest("admin", "test-secret"), request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(Boolean.TRUE.equals(request.getSession(false)
            .getAttribute(AdminSessionInterceptor.ADMIN_SESSION_ATTRIBUTE)));
        assertNotNull(response.getBody().getData().csrfToken());
    }

    @Test
    void failedLoginDoesNotCreateSession() {
        AdminAuthController controller = new AdminAuthController(new AdminCredentialVerifier("test-secret"));
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<R<AdminAuthController.SessionInfo>> response = controller.login(
            new AdminAuthController.LoginRequest("admin", "wrong"), request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals(null, request.getSession(false));
    }

    @Test
    void currentSessionReturnsUnauthorizedWhenNotLoggedIn() {
        AdminAuthController controller = new AdminAuthController(new AdminCredentialVerifier("test-secret"));
        MockHttpServletRequest request = new MockHttpServletRequest();

        ResponseEntity<R<AdminAuthController.SessionInfo>> response = controller.current(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }
}
