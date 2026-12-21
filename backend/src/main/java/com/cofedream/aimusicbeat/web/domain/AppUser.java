package com.cofedream.aimusicbeat.web.domain;

import com.cofedream.aimusicbeat.core.domain.IdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * App user
 *
 * @date : 2025-06-20
 */
@Data
@EntityListeners({AuditingEntityListener.class})
@DynamicInsert
@DynamicUpdate
@Entity
@Table(name = "app_user")
public class AppUser extends IdEntity implements Serializable {
    @Serial
    private static final long serialVersionUID = 6777554283532740972L;

    /**
     * Device code
     */
    @Column(name = "device_code")
    private String deviceCode;

    /**
     * Nickname
     */
    @Column(name = "nickname")
    private String nickname;

    /**
     * Create time
     */
    @CreatedDate
    @Column(name = "create_time")
    private Date createTime;
}
