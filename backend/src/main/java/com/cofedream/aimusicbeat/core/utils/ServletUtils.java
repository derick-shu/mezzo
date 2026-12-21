package com.cofedream.aimusicbeat.core.utils;

import jakarta.servlet.ServletRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Client utility class
 */
@Slf4j
public class ServletUtils {
    /**
     * Get String parameter
     */
    public static String getParameter(String name) {
        return getParameter(name, null);
    }

    /**
     * Get String parameter
     */
    public static String getParameter(String name, String defaultValue) {
        return getRequestOpt().map(req -> req.getParameter(name)).orElse(defaultValue);
    }

    /**
     * Get all request parameters
     *
     * @param request Request object{@link ServletRequest}
     * @return Map
     */
    public static Map<String, String[]> getParams(ServletRequest request) {
        final Map<String, String[]> map = request.getParameterMap();
        return Collections.unmodifiableMap(map);
    }

    /**
     * Get all request parameters
     *
     * @param request Request object{@link ServletRequest}
     * @return Map
     */
    public static Map<String, String> getParamMap(ServletRequest request) {
        Map<String, String> params = new HashMap<>();
        for (Map.Entry<String, String[]> entry : getParams(request).entrySet()) {
            params.put(entry.getKey(), StringUtils.join(entry.getValue(), ","));
        }
        return params;
    }

    /**
     * Get request
     */
    public static HttpServletRequest getRequest() {
        return getRequestAttributes().map(ServletRequestAttributes::getRequest).orElse(null);
    }

    /**
     * Get request
     */
    public static Optional<HttpServletRequest> getRequestOpt() {
        return getRequestAttributes().map(ServletRequestAttributes::getRequest);
    }

    /**
     * Get response
     */
    public static HttpServletResponse getResponse() {
        return getRequestAttributes().map(ServletRequestAttributes::getResponse).orElse(null);
    }

    /**
     * Get response
     */
    public static Optional<HttpServletResponse> getResponseOpt() {
        return getRequestAttributes().map(ServletRequestAttributes::getResponse);
    }

    /**
     * Get session
     */
    public static HttpSession getSession() {
        return getRequest().getSession();
    }

    /**
     * Get request header
     */
    public static String getRequestHeader(String name) {
        return getRequest().getHeader(name);
    }

    public static Optional<ServletRequestAttributes> getRequestAttributes() {
        return Optional.ofNullable(RequestContextHolder.getRequestAttributes())
            .map(ServletRequestAttributes.class::cast);
    }

    /**
     * Render string to the client
     *
     * @param response Render target
     * @param string   String to render
     */
    public static void renderString(HttpServletResponse response, String string) {
        try {
            response.setStatus(HttpStatus.OK.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().print(string);
        } catch (IOException e) {
            log.error("Failed to render string", e);
        }
    }

    /**
     * Content encoding
     *
     * @param str Content
     * @return Encoded content
     */
    public static String urlEncode(String str) {
        return URLEncoder.encode(str, StandardCharsets.UTF_8);
    }

    /**
     * Content decoding
     *
     * @param str Content
     * @return Decoded content
     */
    public static String urlDecode(String str) {
        return URLDecoder.decode(str, StandardCharsets.UTF_8);
    }
}
