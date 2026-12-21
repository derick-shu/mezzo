package com.cofedream.aimusicbeat.web.vo;

import lombok.Data;

/**
 * @date 2025-06-20
 */
@Data
public class LoginVO {
    /**
     * Token
     */
    private String token;
    /**
     * Login IP
     */
    private String loginIp;
}
