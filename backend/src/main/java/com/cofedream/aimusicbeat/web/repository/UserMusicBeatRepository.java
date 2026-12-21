package com.cofedream.aimusicbeat.web.repository;

import com.cofedream.aimusicbeat.core.repository.BaseRepository;
import com.cofedream.aimusicbeat.web.domain.UserMusicBeat;

import java.util.List;

/**
 * User score beat
 *
 * @date : 2025-06-20
 */
public interface UserMusicBeatRepository extends BaseRepository<UserMusicBeat,Long> {

    void deleteByMusicId(Long musicId);

    List<UserMusicBeat> findByMusicId(Long musicId);
}
