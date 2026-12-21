package com.cofedream.aimusicbeat.web.mapstruct;

import com.cofedream.aimusicbeat.web.domain.UserMusic;
import com.cofedream.aimusicbeat.web.domain.UserMusicBeat;
import com.cofedream.aimusicbeat.web.dto.MusicBeatDTO;
import com.cofedream.aimusicbeat.web.vo.UserMusicBeatVO;
import com.cofedream.aimusicbeat.web.vo.UserMusicPageVO;
import com.cofedream.aimusicbeat.web.vo.UserMusicVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

/**
 * @date : 2025-06-21
 */
@Mapper
public interface MusicMapstruct {
    UserMusicBeat toUserMusicBeat(MusicBeatDTO beat);

    @Mapping(target = "beatPage", ignore = true)
    UserMusicVO toUserMusicVO(UserMusic userMusic);

    UserMusicBeatVO toUserMusicBeatVO(UserMusicBeat userMusicBeat);

    @Mapping(target = "id", ignore = true)
    UserMusic copyToSaveUserMusic(UserMusic userMusic);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "musicId", ignore = true)
    UserMusicBeat copyToSaveUserMusicBeat(UserMusicBeat musicBeat);

    List<UserMusicBeat> copyToSaveUserMusicBeat(List<UserMusicBeat> musicBeatList);

    UserMusicPageVO toUserMusicPageVO(UserMusic obj);
}
