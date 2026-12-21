package com.cofedream.aimusicbeat.web.repository;

import com.cofedream.aimusicbeat.core.repository.BaseRepository;
import com.cofedream.aimusicbeat.web.domain.UserCollection;
import com.cofedream.aimusicbeat.web.domain.UserCollectionPrimaryKey;
import com.cofedream.aimusicbeat.web.dto.UserMusicPageDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * @date : 2025-06-22
 */
public interface UserCollectionRepository extends BaseRepository<UserCollection, UserCollectionPrimaryKey> {

    List<UserCollection> findAllByUserIdAndMusicIdIn(Long userId, List<Long> musicIdList);

    long countByUserId(Long userId);

    Page<UserCollection> findAllByUserId(Long userId, Pageable pageable);
}
