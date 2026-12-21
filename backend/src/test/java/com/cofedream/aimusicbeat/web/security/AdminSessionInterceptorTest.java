package com.cofedream.aimusicbeat.web.security;

import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminSessionInterceptorTest {

    private final AdminSessionInterceptor interceptor = new AdminSessionInterceptor();

    @Test
    void deniesAdminApiWithoutAdminSession() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/users");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(401, response.getStatus());
    }

    @Test
    void acceptsReadOnlyRequestWithAdminSession() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/users");
        request.getSession().setAttribute(AdminSessionInterceptor.ADMIN_SESSION_ATTRIBUTE, true);

        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void requiresCsrfTokenForMutationRequests() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/admin/works/12");
        HttpSession session = request.getSession();
        session.setAttribute(AdminSessionInterceptor.ADMIN_SESSION_ATTRIBUTE, true);
        session.setAttribute(AdminSessionInterceptor.CSRF_SESSION_ATTRIBUTE, "csrf-value");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
    }

    @Test
    void acceptsMutationWithMatchingCsrfToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/admin/works/12");
        HttpSession session = request.getSession();
        session.setAttribute(AdminSessionInterceptor.ADMIN_SESSION_ATTRIBUTE, true);
        session.setAttribute(AdminSessionInterceptor.CSRF_SESSION_ATTRIBUTE, "csrf-value");
        request.addHeader(AdminSessionInterceptor.CSRF_HEADER, "csrf-value");

        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }
}
