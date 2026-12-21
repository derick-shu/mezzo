package com.cofedream.aimusicbeat.web.vo;

import jakarta.persistence.Column;
import lombok.Data;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * @date : 2025-06-20
 */
@Data
public class UserMusicBeatVO {

    /**
     * Sort
     */
    private int sort;

    /**
     * Beats per minute
     */
    private int bpm;

    /**
     * Beat
     */
    private int beat;

    /**
     * Note
     */
    private int note;

    /**
     * Loop count
     */
    private int loops;

    /**
     * Beat accents
     */
    private List<Integer> beatAccents;

    /**
     * Create time
     */
    private Date createTime;

    /**
     * Update time
     */
    private Date updateTime;
}
