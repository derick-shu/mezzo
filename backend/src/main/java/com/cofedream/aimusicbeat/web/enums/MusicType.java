package com.cofedream.aimusicbeat.web.enums;

import com.cofedream.aimusicbeat.core.enums.IEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Score type
 *
 * @date 2025-12-19
 */
@Getter
@RequiredArgsConstructor
public enum MusicType implements IEnum {
    /**
     * Single
     */
    SINGLE(1, "Single-staff score"),
    /**
     * Dual
     */
    DUAL(2, "Dual-staff score"),
    ;
    private final Integer code;
    private final String desc;

    @JsonCreator
    public static MusicType of(Integer code) {
        return IEnum.of(values(), code);
    }
}
