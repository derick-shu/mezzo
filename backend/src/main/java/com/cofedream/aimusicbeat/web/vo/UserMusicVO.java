package com.cofedream.aimusicbeat.web.vo;

import com.cofedream.aimusicbeat.web.enums.UserMusicStatus;
import jakarta.persistence.Column;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Date;
import java.util.List;

/**
 * @date : 2025-06-20
 */
@Data
public class UserMusicVO {

    /**
     * Name
     */
    private String name;

    /**
     * Status<br>
     * 0: parsing<br>
     * 1: parse completed<br>
     */
    private UserMusicStatus status;

    /**
     * Source primary key
     */
    private Long sourceId;

    /**
     * Whether the source was modified
     */
    private Boolean sourceModified;

    /**
     * Create time
     */
    private Date createTime;

    /**
     * Update time
     */
    private Date updateTime;

    /**
     * Score path
     */
    private List<String> pagePath;
    /**
     * Beat page
     */
    private List<UserMusicBeatPageVO> beatPage;
}
