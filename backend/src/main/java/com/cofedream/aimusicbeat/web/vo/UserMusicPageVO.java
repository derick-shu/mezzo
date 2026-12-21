package com.cofedream.aimusicbeat.web.vo;

import com.cofedream.aimusicbeat.web.enums.MusicAccessType;
import com.cofedream.aimusicbeat.web.enums.UserMusicStatus;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @date : 2025-06-21
 */
@Data
public class UserMusicPageVO implements Serializable {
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
    /**
     * Access type<br>
     * 1: public<br>
     * 2: private<br>
     */
    private MusicAccessType accessType;
    /**
     * Status<br>
     * 0: parsing<br>
     * 1: parse completed<br>
     */
    private UserMusicStatus status;
    // Custom fields
    /**
     * Cover
     */
    private String cover;
    /**
     * Author name
     */
    private String authorName;
    /**
     * Whether owned by current user
     */
    private boolean owner;

}
