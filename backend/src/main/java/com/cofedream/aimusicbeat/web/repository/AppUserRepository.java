package com.cofedream.aimusicbeat.web.repository;

import com.cofedream.aimusicbeat.core.repository.BaseRepository;
import com.cofedream.aimusicbeat.web.domain.AppUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * App user
 *
 * @date : 2025-06-20
 */
public interface AppUserRepository extends BaseRepository<AppUser,Long> {

    AppUser findFirstByDeviceCode(String deviceCode);

    boolean existsByNicknameAndIdNot(String nickname, Long id);

    Page<AppUser> findByNicknameContainingIgnoreCase(String nickname, Pageable pageable);
}
