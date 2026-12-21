package com.cofedream.aimusicbeat.web.service;

import com.cofedream.aimusicbeat.core.domain.IdEntity;
import com.cofedream.aimusicbeat.security.utils.SecurityUtils;
import com.cofedream.aimusicbeat.task.constants.ChannelName;
import com.cofedream.aimusicbeat.web.domain.*;
import com.cofedream.aimusicbeat.web.dto.AppUserNicknameEditDTO;
import com.cofedream.aimusicbeat.web.dto.UserMusicPageDTO;
import com.cofedream.aimusicbeat.web.enums.UserMusicStatus;
import com.cofedream.aimusicbeat.web.mapstruct.MusicMapstruct;
import com.cofedream.aimusicbeat.web.repository.AppUserRepository;
import com.cofedream.aimusicbeat.web.repository.UserCollectionRepository;
import com.cofedream.aimusicbeat.web.repository.UserMusicBeatRepository;
import com.cofedream.aimusicbeat.web.repository.UserMusicRepository;
import com.cofedream.aimusicbeat.web.vo.AppUserProfileVO;
import com.cofedream.aimusicbeat.web.vo.UserMusicPageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.Assert;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * @date : 2025-06-22
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class UserService {
    private final AppUserRepository appUserRepository;
    private final UserCollectionRepository userCollectionRepository;
    private final UserMusicRepository userMusicRepository;
    private final UserMusicBeatRepository userMusicBeatRepository;
    private final MusicMapstruct musicMapstruct;

    private final StringRedisTemplate stringRedisTemplate;

    public AppUserProfileVO findProfileById(Long userId) {
        AppUser appUser = appUserRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        AppUserProfileVO vo = new AppUserProfileVO();
        vo.setNickname(appUser.getNickname());
        vo.setCreateTime(appUser.getCreateTime());
        vo.setCollectCount(userCollectionRepository.countByUserId(userId));
        vo.setWorksCount(userMusicRepository.countByUserIdAndSourceIdIsNull(userId));
        vo.setReworksCount(userMusicRepository.countByUserIdAndSourceIdIsNotNull(userId));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long nicknameEdit(Long userId, AppUserNicknameEditDTO dto) {
        // Check whether the new nickname already exists
        Assert.isTrue(!appUserRepository.existsByNicknameAndIdNot(dto.getNickname(), userId), "Nickname already exists");
        AppUser appUser = appUserRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Assert.isTrue(!Objects.equals(appUser.getNickname(), dto.getNickname()), "Nickname not changed");
        appUser.setNickname(dto.getNickname());
        return userId;
    }

    public Page<UserMusicPageVO> getCollectPage(Long userId, UserMusicPageDTO dto) {
        PageRequest pr = PageRequest.of(dto.getPageNum() - 1, dto.getPageSize(), Sort.Direction.DESC, "id");
        Page<UserCollection> page = userCollectionRepository.findAllByUserId(userId, pr);
        if (page.isEmpty()) {
            return Page.empty();
        }
        // Prefetch related data
        List<UserCollection> collectionList = page.getContent();
        List<Long> musicIdList = collectionList.stream().map(UserCollection::getMusicId).toList();
        Map<Long, UserMusic> musicMap = userMusicRepository.findAllById(musicIdList)
            .stream().collect(Collectors.toMap(IdEntity::getId, Function.identity()));
        Map<Long, String> sourceAutherMap = userMusicRepository.findAllById(musicIdList)
            .stream().collect(Collectors.toMap(IdEntity::getId, obj -> {
                long authorId = obj.getUserId();
                return appUserRepository.findById(authorId)
                    .map(AppUser::getNickname)
                    .orElse("Unknown");
            }));
        // Build response
        return page.map(o -> {
            UserMusicPageVO vo = new UserMusicPageVO();
            vo.setId(o.getMusicId());
            vo.setCreateTime(o.getCreateTime());
            Optional.ofNullable(musicMap.get(o.getMusicId()))
                .ifPresent(m -> {
                    vo.setAccessType(m.getAccessType());
                    vo.setName(m.getName());
                    vo.setCover(m.getPagePath().get(0));
                    vo.setStatus(m.getStatus());
                    vo.setAuthorName(sourceAutherMap.getOrDefault(m.getId(), "Unknown"));
                    vo.setOwner(false);
                });
            return vo;
        });
    }

    public Page<UserMusicPageVO> getWorksPage(Long userId, UserMusicPageDTO dto) {
        PageRequest pr = PageRequest.of(dto.getPageNum() - 1, dto.getPageSize(), Sort.Direction.DESC, "id");
        Page<UserMusic> page = userMusicRepository.findByUserIdAndSourceIdIsNullAndDeletedFalse(userId, pr);
        if (page.isEmpty()) {
            return Page.empty();
        }
        // Build response
        return page.map(o -> {
            UserMusicPageVO vo = musicMapstruct.toUserMusicPageVO(o);
            vo.setCover(o.getPagePath().get(0));
            vo.setOwner(true);
            return vo;
        });
    }

    public Page<UserMusicPageVO> getReworksPage(Long userId, UserMusicPageDTO dto) {
        PageRequest pr = PageRequest.of(dto.getPageNum() - 1, dto.getPageSize(), Sort.Direction.DESC, "id");
        Page<UserMusic> page = userMusicRepository.findByUserIdAndSourceIdIsNotNullAndDeletedFalse(userId, pr);
        if (page.isEmpty()) {
            return Page.empty();
        }
        // Prefetch related data
        Map<Long, String> sourceAutherMap = userMusicRepository.findAllById(page.stream().map(UserMusic::getSourceId).toList())
            .stream().collect(Collectors.toMap(IdEntity::getId, obj -> {
                long authorId = obj.getUserId();
                return appUserRepository.findById(authorId)
                    .map(AppUser::getNickname)
                    .orElse("Unknown");
            }));
        // Build response
        return page.map(o -> {
            UserMusicPageVO vo = musicMapstruct.toUserMusicPageVO(o);
            vo.setCover(o.getPagePath().get(0));
            vo.setAuthorName(sourceAutherMap.getOrDefault(o.getSourceId(), "Unknown"));
            vo.setOwner(false);
            return vo;
        });
    }

    public void collectAdd(Long userId, Long userMusicId) {
        Assert.isTrue(MusicAccess.canView(userMusicRepository.findById(userMusicId).orElse(null), userId), "Music not found");
        Assert.isTrue(!userMusicRepository.existsByIdAndUserId(userMusicId, userId), "Cannot collect own music");
        Assert.isTrue(!userCollectionRepository.existsById(new UserCollectionPrimaryKey(userId, userMusicId)), "Already collected");
        UserCollection entity = new UserCollection();
        entity.setUserId(userId);
        entity.setMusicId(userMusicId);
        userCollectionRepository.save(entity);
    }

    public void collectDelete(Long userId, Long userMusicId) {
        Assert.isTrue(userMusicRepository.existsByIdAndDeletedFalse(userMusicId), "Music not found");
        userCollectionRepository.deleteById(new UserCollectionPrimaryKey(userId, userMusicId));
    }

    public Long rework(Long id) {
        Long userId = SecurityUtils.getUserId();
        Assert.isTrue(!userMusicRepository.existsByUserIdAndSourceId(userId, id), "Has been reworked");
        //
        UserMusic userMusic = userMusicRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Music not found"));
        // Only public scores (or your own) can be copied
        Assert.isTrue(MusicAccess.canView(userMusic, userId), "Music not found");
        List<UserMusicBeat> musicBeatList = userMusicBeatRepository.findByMusicId(userMusic.getId());
        // Add
        UserMusic newUserMusic = musicMapstruct.copyToSaveUserMusic(userMusic);
        newUserMusic.setUserId(userId);
        newUserMusic.setSourceId(id);
        userMusicRepository.save(newUserMusic);
        List<UserMusicBeat> newMusicBeatList = musicMapstruct.copyToSaveUserMusicBeat(musicBeatList);
        newMusicBeatList.forEach(o -> o.setMusicId(newUserMusic.getId()));
        userMusicBeatRepository.saveAll(newMusicBeatList);
        return newUserMusic.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long reParse(Long id) {
        Long userId = SecurityUtils.getUserId();
        UserMusic userMusic = userMusicRepository.findByIdAndUserId(id, userId).orElseThrow(() -> new IllegalArgumentException("Music not found"));
        Assert.isTrue(!Boolean.TRUE.equals(userMusic.getDeleted()), "Music not found");
        Assert.isTrue(UserMusicStatus.FAILED.eq(userMusic.getStatus()), "Music status is not failed");
        userMusic.setStatus(UserMusicStatus.PARSING);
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
        return id;
    }
}
