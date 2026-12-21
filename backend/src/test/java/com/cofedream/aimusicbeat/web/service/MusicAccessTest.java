package com.cofedream.aimusicbeat.web.service;

import com.cofedream.aimusicbeat.web.domain.UserMusic;
import com.cofedream.aimusicbeat.web.enums.MusicAccessType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MusicAccessTest {

    private static UserMusic music(long owner, MusicAccessType access, boolean deleted) {
        UserMusic m = new UserMusic();
        m.setUserId(owner);
        m.setAccessType(access);
        m.setDeleted(deleted);
        return m;
    }

    @Test
    void ownerSeesPrivateScore() {
        assertTrue(MusicAccess.canView(music(1, MusicAccessType.PRIVATE, false), 1L));
    }

    @Test
    void otherUsersCannotSeePrivateScore() {
        assertFalse(MusicAccess.canView(music(1, MusicAccessType.PRIVATE, false), 2L));
    }

    @Test
    void everyoneSeesPublicScore() {
        assertTrue(MusicAccess.canView(music(1, MusicAccessType.PUBLIC, false), 2L));
    }

    @Test
    void deletedOrMissingScoreIsHidden() {
        assertFalse(MusicAccess.canView(music(1, MusicAccessType.PUBLIC, true), 1L));
        assertFalse(MusicAccess.canView(null, 1L));
    }
}
