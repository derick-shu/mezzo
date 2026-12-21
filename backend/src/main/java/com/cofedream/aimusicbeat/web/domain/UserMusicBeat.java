package com.cofedream.aimusicbeat.web.domain;

import com.cofedream.aimusicbeat.core.domain.IdEntity;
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
 * User score beat
 *
 * @date : 2025-06-20
 */
@Data
@EntityListeners({AuditingEntityListener.class})
@DynamicInsert
@DynamicUpdate
@Entity
@Table(name = "user_music_beat")
public class UserMusicBeat extends IdEntity implements Serializable {
    @Serial
    private static final long serialVersionUID = 550848189026341452L;

    /**
     * Score primary key
     */
    @Column(name = "music_id")
    private Long musicId;

    /**
     * Page
     */
    @Column(name = "page")
    private int page;

    /**
     * Sort
     */
    @Column(name = "sort")
    private int sort;

    /**
     * Beats per minute
     */
    @Column(name = "bpm")
    private int bpm;

    /**
     * Beat
     */
    @Column(name = "beat")
    private int beat;

    /**
     * Note
     */
    @Column(name = "note")
    private int note;

    /**
     * Loop count
     */
    @Column(name = "loops")
    private int loops;

    /**
     * Beat accents
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "beat_accents")
    private List<Integer> beatAccents;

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
