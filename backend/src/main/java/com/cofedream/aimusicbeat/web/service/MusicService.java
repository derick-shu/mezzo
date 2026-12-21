package com.cofedream.aimusicbeat.web.service;

import com.cofedream.aimusicbeat.security.utils.SecurityUtils;
import com.cofedream.aimusicbeat.task.constants.ChannelName;
import com.cofedream.aimusicbeat.web.domain.AppUser;
import com.cofedream.aimusicbeat.web.domain.UserCollection;
import com.cofedream.aimusicbeat.web.domain.UserMusic;
import com.cofedream.aimusicbeat.web.domain.UserMusicBeat;
import com.cofedream.aimusicbeat.web.dto.MusicAddDTO;
import com.cofedream.aimusicbeat.web.dto.MusicBeatDTO;
import com.cofedream.aimusicbeat.web.dto.MusicEditDTO;
import com.cofedream.aimusicbeat.web.dto.MusicPageDTO;
import com.cofedream.aimusicbeat.web.enums.MusicAccessType;
import com.cofedream.aimusicbeat.web.enums.UserMusicStatus;
import com.cofedream.aimusicbeat.web.mapstruct.MusicMapstruct;
import com.cofedream.aimusicbeat.web.repository.AppUserRepository;
import com.cofedream.aimusicbeat.web.repository.UserCollectionRepository;
import com.cofedream.aimusicbeat.web.repository.UserMusicBeatRepository;
import com.cofedream.aimusicbeat.web.repository.UserMusicRepository;
import com.cofedream.aimusicbeat.web.utils.FileNames;
import com.cofedream.aimusicbeat.web.vo.MusicPageVO;
import com.cofedream.aimusicbeat.web.vo.UserMusicBeatPageVO;
import com.cofedream.aimusicbeat.web.vo.UserMusicBeatVO;
import com.cofedream.aimusicbeat.web.vo.UserMusicVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.Assert;

import java.util.*;
import java.util.stream.Collectors;


/**
 * @date : 2025-06-21
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class MusicService {
    private final AppUserRepository appUserRepository;
    private final UserMusicRepository userMusicRepository;
    private final UserMusicBeatRepository userMusicBeatRepository;
    private final UserCollectionRepository userCollectionRepository;
    //
    private final MusicMapstruct musicMapstruct;

    private final StringRedisTemplate stringRedisTemplate;

    @Transactional(rollbackFor = Exception.class)
    public Long add(MusicAddDTO dto) {
        Long userId = SecurityUtils.getUserId();
        // Pages must be paths returned by the upload endpoints; the recognition worker reads them from disk
        Assert.isTrue(dto.getPageList() != null && !dto.getPageList().isEmpty(), "No pages uploaded");
        Assert.isTrue(dto.getPageList().stream().allMatch(FileNames::isPagePath), "Invalid page path");
        UserMusic userMusic = new UserMusic();
        userMusic.setUserId(userId);
        userMusic.setName(dto.getName());
        userMusic.setType(dto.getType());
        userMusic.setAccessType(dto.getAccessType());
        userMusic.setStatus(UserMusicStatus.PARSING);
        userMusic.setPagePath(dto.getPageList());
        userMusicRepository.save(userMusic);
        // Send parse message
        TransactionSynchronizationManager.registerSynchronization(
            new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    // Execute after transaction commit succeeds
                    stringRedisTemplate.convertAndSend(ChannelName.IMAGE_RECOGNITION, String.valueOf(userMusic.getId()));
                }
            }
        );

        return userMusic.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long edit(@Valid MusicEditDTO dto) {
        Long userId = SecurityUtils.getUserId();
        UserMusic userMusic = userMusicRepository.findByIdAndUserId(dto.getId(), userId)
            .orElseThrow(() -> new IllegalArgumentException("Music not found"));
        Assert.isTrue(UserMusicStatus.PARSE_COMPLETED.eq(userMusic.getStatus()), "Music not parse complete");
        // Check whether beat page count matches
        Assert.isTrue(Objects.equals(dto.getBeatPage().size(), userMusic.getPagePath().size()), "Beat page size not match");
        // Delete first, then save
        userMusicBeatRepository.deleteByMusicId(userMusic.getId());
        userMusicBeatRepository.saveAll(dto.getBeatPage().stream()
            .flatMap(page -> {
                List<MusicBeatDTO> beatList = page.getBeatList();
                return beatList.stream().map(beat -> {
                    UserMusicBeat musicBeat = musicMapstruct.toUserMusicBeat(beat);
                    musicBeat.setMusicId(userMusic.getId());
                    musicBeat.setPage(page.getPage());
                    return musicBeat;
                });
            }).toList());
        return userMusic.getId();
    }

    public Page<MusicPageVO> selectPage(MusicPageDTO dto) {
        Long userId = SecurityUtils.getUserId();
        PageRequest pr = PageRequest.of(dto.getPageNum() - 1, dto.getPageSize(), Sort.Direction.DESC, "id");
        Page<UserMusic> page;
        if (StringUtils.isNotBlank(dto.getKeywork())) {
            // If a keyword is present, search by keyword
            if (Objects.equals(dto.getType(), 1)) {
                page = userMusicRepository.findPublicByOwnerNickname(MusicAccessType.PUBLIC, UserMusicStatus.PARSE_COMPLETED, dto.getKeywork(), pr);
            } else if (Objects.equals(dto.getType(), 2)) {
                page = userMusicRepository.findByAccessTypeAndStatusAndNameContainingIgnoreCaseAndDeletedFalse(MusicAccessType.PUBLIC, UserMusicStatus.PARSE_COMPLETED, dto.getKeywork(), pr);
            } else {
                throw new IllegalArgumentException("Music search type not support");
            }
        } else {
            page = userMusicRepository.findByAccessTypeAndStatusAndDeletedFalse(MusicAccessType.PUBLIC, UserMusicStatus.PARSE_COMPLETED, pr);
        }
        if (page.isEmpty()) {
            return Page.empty();
        }
        // Prefetch related data
        List<UserMusic> musicList = page.getContent();
        List<Long> userIdList = musicList.stream().map(UserMusic::getUserId).toList();
        List<Long> musicIdList = musicList.stream().map(UserMusic::getId).toList();
        //
        Map<Long, String> appUserMap = appUserRepository.findAllById(userIdList).stream()
            .collect(Collectors.toMap(AppUser::getId, AppUser::getNickname));
        Set<Long> collectedId = userCollectionRepository.findAllByUserIdAndMusicIdIn(userId, musicIdList).stream()
            .map(UserCollection::getMusicId).collect(Collectors.toSet());
        // Build response
        return page.map(o -> {
            MusicPageVO vo = new MusicPageVO();
            vo.setId(o.getId());
            vo.setName(o.getName());
            vo.setCreateTime(o.getCreateTime());
            //
            vo.setAuthorName(appUserMap.get(o.getUserId()));
            vo.setCover(o.getPagePath().get(0));
            vo.setCollectible(!Objects.equals(userId, o.getUserId())); // Collectible if publisher is not the current user
            vo.setCollected(collectedId.contains(o.getId()));
            return vo;
        });
    }

    public UserMusicVO selectById(Long id) {
        UserMusic userMusic = userMusicRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Music not found"));
        // Private scores are visible only to their owner (same message, so IDs can't be probed)
        if (!MusicAccess.canView(userMusic, SecurityUtils.getUserId())) throw new IllegalArgumentException("Music not found");
        List<UserMusicBeat> musicBeatList = userMusicBeatRepository.findByMusicId(id);
        UserMusicVO vo = musicMapstruct.toUserMusicVO(userMusic);
        // Set beats
        vo.setBeatPage(musicBeatList.stream().collect(Collectors.groupingBy(UserMusicBeat::getPage, TreeMap::new, Collectors.toList()))
            .entrySet()
            .stream().map(entry -> {
                Integer key = entry.getKey();
                List<UserMusicBeat> value = entry.getValue();
                UserMusicBeatPageVO pageVO = new UserMusicBeatPageVO();
                pageVO.setPage(key);
                pageVO.setBeatList(value.stream().map(musicMapstruct::toUserMusicBeatVO)
                    .sorted(Comparator.comparing(UserMusicBeatVO::getSort))
                    .toList());
                return pageVO;
            }).sorted(Comparator.comparing(UserMusicBeatPageVO::getPage)).toList());
        return vo;
    }
}
