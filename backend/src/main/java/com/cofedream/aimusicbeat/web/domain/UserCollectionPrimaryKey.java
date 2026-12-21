package com.cofedream.aimusicbeat.web.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * @date : 2025-06-22
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class UserCollectionPrimaryKey implements Serializable {
    @Serial
    private static final long serialVersionUID = 8260017170920609377L;

    /**
     * User primary key
     */
    @Column(name = "user_id")
    private Long userId;
    /**
     * Score primary key
     */
    @Column(name = "music_id")
    private Long musicId;
}
