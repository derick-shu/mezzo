package com.cofedream.aimusicbeat.web.service;

import com.cofedream.aimusicbeat.web.domain.UserMusic;
import com.cofedream.aimusicbeat.web.enums.MusicAccessType;

import java.util.Objects;

/**
 * Who may see a score: its owner always; everyone else only if it is public and not deleted.
 */
public final class MusicAccess {

    private MusicAccess() {
    }

    public static boolean canView(UserMusic music, Long userId) {
        if (music == null || Boolean.TRUE.equals(music.getDeleted())) {
            return false;
        }
        return Objects.equals(music.getUserId(), userId) || MusicAccessType.PUBLIC.equals(music.getAccessType());
    }
}
