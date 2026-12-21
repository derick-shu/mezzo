package com.cofedream.aimusicbeat.web.controller;

import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.core.page.TableDataInfo;
import com.cofedream.aimusicbeat.security.utils.SecurityUtils;
import com.cofedream.aimusicbeat.web.dto.AppUserNicknameEditDTO;
import com.cofedream.aimusicbeat.web.dto.UserMusicPageDTO;
import com.cofedream.aimusicbeat.web.service.UserService;
import com.cofedream.aimusicbeat.web.vo.AppUserProfileVO;
import com.cofedream.aimusicbeat.web.vo.MusicPageVO;
import com.cofedream.aimusicbeat.web.vo.UserMusicPageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * User
 *
 * @date : 2025-06-22
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/user")
public class UserController {

    private final UserService userService;

    /**
     * User profile
     */
    @GetMapping("/profile")
    public R<AppUserProfileVO> profile() {
        return R.ok(userService.findProfileById(SecurityUtils.getUserId()));
    }

    /**
     * Edit nickname
     */
    @PutMapping("/nickname")
    public R<?> nicknameEdit(@Validated @RequestBody AppUserNicknameEditDTO dto) {
        return R.ok(userService.nicknameEdit(SecurityUtils.getUserId(),dto));
    }

    /**
     * Favorite pagination
     */
    @GetMapping("/collect/page")
    public TableDataInfo<UserMusicPageVO> collectPage(@Validated UserMusicPageDTO dto) {
        return new TableDataInfo<>(userService.getCollectPage(SecurityUtils.getUserId(), dto));
    }

    /**
     * Uploaded works pagination
     */
    @GetMapping("/works/page")
    public TableDataInfo<UserMusicPageVO> worksPage(@Validated UserMusicPageDTO dto) {
        return new TableDataInfo<>(userService.getWorksPage(SecurityUtils.getUserId(),dto));
    }

    /**
     * Reworked works pagination
     */
    @GetMapping("/reworks/page")
    public TableDataInfo<UserMusicPageVO> reworksPage(@Validated UserMusicPageDTO dto) {
        return new TableDataInfo<>(userService.getReworksPage(SecurityUtils.getUserId(), dto));
    }

}
