package com.cofedream.aimusicbeat.web.dto;

import com.cofedream.aimusicbeat.security.domain.LoginUser;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.io.Serializable;

/**
 * @date 2024-08-19
 */
@Getter
@Setter
@ToString(callSuper = true)
public class AppLoginUser extends LoginUser implements UserDetails, Serializable {
    @Serial
    private static final long serialVersionUID = -8605191513062581067L;
    /**
     * Application unique ID
     */
    private String appId;

    /**
     * User unique ID
     */
    private String userId;

    /**
     * Open ID under the application
     */
    private String openId;

    /**
     * Union ID under the application group
     */
    private String unionId;
    /**
     * Nickname
     */
    private String nickname;
    /**
     * User avatar
     */
    private String avatar;
    /**
     * Phone number
     */
    private String phoneNumber;
    /**
     * Whether enabled
     */
    private boolean enabled;
}
