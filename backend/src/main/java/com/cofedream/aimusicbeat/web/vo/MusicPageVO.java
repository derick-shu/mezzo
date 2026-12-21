package com.cofedream.aimusicbeat.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @date : 2025-06-21
 */
@Data
public class MusicPageVO implements Serializable {
    @Serial
    private static final long serialVersionUID = -2477407569114870794L;
    /**
     * Primary key
     */
    private Long id;
    /**
     * Name
     */
    private String name;
    /**
     * Create time
     */
    private Date createTime;
    // Custom fields
    /**
     * Nickname
     */
    private String authorName;
    /**
     * Cover
     */
    private String cover;
    /**
     * Collectible
     */
    private Boolean collectible;
    /**
     * Already favorited
     */
    private Boolean collected;
}
