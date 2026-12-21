package com.cofedream.aimusicbeat.web.vo;

import jakarta.persistence.Column;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @date : 2025-06-22
 */
@Data
public class AppUserProfileVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 2333393687709795137L;
    /**
     * Nickname
     */
    private String nickname;

    /**
     * Create time
     */
    private Date createTime;
    /**
     * Favorite count
     */
    public long collectCount;
    /**
     * Works count
     */
    public long worksCount;
    /**
     * Reworked works count
     */
    public long reworksCount;
}
