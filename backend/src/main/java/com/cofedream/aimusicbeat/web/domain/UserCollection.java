package com.cofedream.aimusicbeat.web.domain;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.domain.Persistable;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * User favorite
 *
 * @date : 2025-06-20
 */
@Data
@EntityListeners({AuditingEntityListener.class})
@DynamicInsert
@DynamicUpdate
@Entity
@Table(name = "user_collection")
@IdClass(UserCollectionPrimaryKey.class)
public class UserCollection implements Persistable<UserCollectionPrimaryKey>, Serializable {
    @Serial
    private static final long serialVersionUID = 6777554283532740972L;

    /**
     * User primary key
     */
    @Id
    @Column(name = "user_id")
    private Long userId;
    /**
     * Score primary key
     */
    @Id
    @Column(name = "music_id")
    private Long musicId;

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

    @Override
    public boolean isNew() {
        return getId() == null;
    }

    @Override
    public UserCollectionPrimaryKey getId() {
        if (userId == null || musicId == null) {
            return null;
        }
        UserCollectionPrimaryKey key = new UserCollectionPrimaryKey();
        key.setUserId(userId);
        key.setMusicId(musicId);
        return key;
    }
}
