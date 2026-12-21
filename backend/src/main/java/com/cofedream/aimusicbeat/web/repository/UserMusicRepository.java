package com.cofedream.aimusicbeat.web.repository;

import com.cofedream.aimusicbeat.core.repository.BaseRepository;
import com.cofedream.aimusicbeat.web.domain.UserMusic;
import com.cofedream.aimusicbeat.web.enums.MusicAccessType;
import com.cofedream.aimusicbeat.web.enums.UserMusicStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * User score
 *
 * @date : 2025-06-20
 */
public interface UserMusicRepository extends BaseRepository<UserMusic,Long> {

    Optional<UserMusic> findByIdAndUserId(Long id, Long userId);

    Page<UserMusic> findByAccessTypeAndStatus(MusicAccessType musicAccessType, UserMusicStatus userMusicStatus, Pageable pageable);

    Page<UserMusic> findByAccessTypeAndStatusAndNameContainingIgnoreCase(MusicAccessType musicAccessType, UserMusicStatus parseComplete, String name, Pageable pageable);

    @Query(value = "SELECT u FROM UserMusic u INNER JOIN AppUser au ON u.userId=au.id WHERE u.accessType=?1 AND u.status=?2 AND u.deleted=false AND au.nickname LIKE %?3%")
    Page<UserMusic> findPublicByOwnerNickname(MusicAccessType accessType, UserMusicStatus status, String nickname, Pageable pageable);

    @Query(value = """
        SELECT u FROM UserMusic u
        INNER JOIN AppUser au ON u.userId = au.id
        WHERE u.accessType = ?1 AND u.status = ?2 AND au.nickname LIKE %?3%
        """)
    Page<UserMusic> findByAccessTypeAndStatusAndUserNickname(MusicAccessType musicAccessType, UserMusicStatus userMusicStatus, String keywork, Pageable pageable);

    long countByUserIdAndSourceIdIsNull(Long userId);

    long countByUserIdAndSourceIdIsNotNull(Long userId);

    Page<UserMusic> findByUserIdAndSourceIdIsNull(Long userId, Pageable pageable);

    Page<UserMusic> findByUserIdAndSourceIdIsNotNull(Long userId, Pageable pageable);

    boolean existsByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndSourceId(long userId, Long sourceId);

    Page<UserMusic> findByDeleted(Boolean deleted, Pageable pageable);

    Page<UserMusic> findByDeletedAndStatus(Boolean deleted, UserMusicStatus status, Pageable pageable);

    Page<UserMusic> findByDeletedAndNameContainingIgnoreCase(Boolean deleted, String name, Pageable pageable);

    Page<UserMusic> findByDeletedAndStatusAndNameContainingIgnoreCase(Boolean deleted, UserMusicStatus status, String name, Pageable pageable);

    Page<UserMusic> findByDeletedAndUserId(Boolean deleted, Long userId, Pageable pageable);

    Page<UserMusic> findByDeletedAndUserIdAndStatus(Boolean deleted, Long userId, UserMusicStatus status, Pageable pageable);

    Page<UserMusic> findByDeletedAndUserIdAndNameContainingIgnoreCase(Boolean deleted, Long userId, String name, Pageable pageable);

    Page<UserMusic> findByDeletedAndUserIdAndStatusAndNameContainingIgnoreCase(Boolean deleted, Long userId, UserMusicStatus status, String name, Pageable pageable);

    Page<UserMusic> findByUserIdAndSourceIdIsNullAndDeletedFalse(Long userId, Pageable pageable);

    Page<UserMusic> findByUserIdAndSourceIdIsNotNullAndDeletedFalse(Long userId, Pageable pageable);

    Page<UserMusic> findByAccessTypeAndStatusAndDeletedFalse(MusicAccessType accessType, UserMusicStatus status, Pageable pageable);

    Page<UserMusic> findByAccessTypeAndStatusAndNameContainingIgnoreCaseAndDeletedFalse(MusicAccessType accessType, UserMusicStatus status, String name, Pageable pageable);

    boolean existsByIdAndDeletedFalse(Long id);

    List<UserMusic> findByStatusAndDeletedFalse(UserMusicStatus status);
}
