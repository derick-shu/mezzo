package com.cofedream.aimusicbeat.web.domain;

import com.cofedream.aimusicbeat.core.domain.IdEntity;
import com.cofedream.aimusicbeat.web.enums.MusicAccessType;
import com.cofedream.aimusicbeat.web.enums.MusicType;
import com.cofedream.aimusicbeat.web.enums.UserMusicStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * User score
 *
 * @date : 2025-06-20
 */
@Data
@EntityListeners({AuditingEntityListener.class})
@DynamicInsert
@DynamicUpdate
@Entity
@Table(name = "user_music")
public class UserMusic extends IdEntity implements Serializable {
    @Serial
    private static final long serialVersionUID = 3918188411414204653L;

    /**
     * User primary key
     */
    @Column(name = "user_id")
    private long userId;

    /**
     * Name
     */
    @Column(name = "name")
    private String name;
    /**
     * Score type
     */
    @Column(name = "type")
    private MusicType type;

    /**
     * Status
     */
    @Column(name = "status")
    private UserMusicStatus status;
    /**
     * Access type
     */
    @Column(name = "access_type")
    private MusicAccessType accessType;

    /**
     * Score path
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "page_path")
    private List<String> pagePath;

    /**
     * Parsed score path
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parsed_page_path")
    private List<String> parsedPagePath;

    /**
     * Source primary key
     */
    @Column(name = "source_id")
    private Long sourceId;

    /**
     * Whether the source was modified
     */
    @Column(name = "source_modified")
    private Boolean sourceModified;

    @Column(name = "original_pdf_path")
    private String originalPdfPath;

    @Column(name = "deleted", nullable = false)
    private Boolean deleted = false;

    /**
     * Create time
     */
    @CreatedDate
    @Column(name = "create_time")
    private Date createTime;

    /**
     * Update time
     */
    @LastModifiedDate
    @Column(name = "update_time")
    private Date updateTime;
}
