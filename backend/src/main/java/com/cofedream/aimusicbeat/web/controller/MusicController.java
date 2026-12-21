package com.cofedream.aimusicbeat.web.controller;

import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.core.page.TableDataInfo;
import com.cofedream.aimusicbeat.security.utils.SecurityUtils;
import com.cofedream.aimusicbeat.web.dto.MusicAddDTO;
import com.cofedream.aimusicbeat.web.dto.MusicEditDTO;
import com.cofedream.aimusicbeat.web.dto.MusicPageDTO;
import com.cofedream.aimusicbeat.web.service.MusicService;
import com.cofedream.aimusicbeat.web.service.UserService;
import com.cofedream.aimusicbeat.web.vo.MusicPageVO;
import com.cofedream.aimusicbeat.web.vo.UserMusicVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * Score
 *
 * @date : 2025-06-21
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/music")
public class MusicController {

    private final MusicService musicService;
    private final UserService userService;

    /**
     * Paginated list
     */
    @GetMapping("/page")
    public TableDataInfo<MusicPageVO> page(@Validated MusicPageDTO dto) {
        Page<MusicPageVO> musicPageVOS = musicService.selectPage(dto);
        return new TableDataInfo<>(musicPageVOS);
    }

    /**
     * Add
     */
    @PostMapping
    public R<Long> add(@Validated @RequestBody MusicAddDTO dto) {
        return R.ok(musicService.add(dto));
    }

    /**
     * Edit
     */
    @PutMapping
    public R<?> edit(@Validated @RequestBody MusicEditDTO dto) {
        return R.ok(musicService.edit(dto));
    }

    /**
     * Details
     */
    @GetMapping("/{id}")
    public R<UserMusicVO> get(@PathVariable Long id) {
        UserMusicVO userMusicVO = musicService.selectById(id);
        return R.ok(userMusicVO);
    }

    /**
     * Favorite
     */
    @PostMapping("/collect/{id}")
    public R<?> collectAdd(@PathVariable Long id) {
        userService.collectAdd(SecurityUtils.getUserId(), id);
        return R.ok();
    }

    /**
     * Remove favorite
     */
    @DeleteMapping("/collect/{id}")
    public R<?> collectDelete(@PathVariable Long id) {
        userService.collectDelete(SecurityUtils.getUserId(), id);
        return R.ok();
    }

    /**
     * Rework
     *
     * @apiNote Other users' works must be reworked before they can be edited; returns the reworked work ID
     */
    @PostMapping("/rework/{id}")
    public R<Long> rework(@PathVariable Long id) {
        return R.ok(userService.rework(id));
    }

    /**
     * Re-parse<br>
     * Only failed works can be re-parsed
     */
    @PutMapping("/reparse/{id}")
    public R<Long> reParse(@PathVariable Long id) {
        return R.ok(userService.reParse(id));
    }

}
