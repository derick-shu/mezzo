package com.cofedream.aimusicbeat.web.vo;

import lombok.Data;

import java.util.List;

/**
 * @date : 2025-06-20
 */
@Data
public class UserMusicBeatPageVO {

    /**
     * Page
     */
    private int page;
    /**
     * Beat
     */
    private List<UserMusicBeatVO> beatList;
}
