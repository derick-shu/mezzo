package com.cofedream.aimusicbeat.web.enums;

import com.cofedream.aimusicbeat.core.enums.IEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @date : 2025-07-08
 */
@Getter
@RequiredArgsConstructor
public enum MusicAccessType implements IEnum {
    PUBLIC(1),
    PRIVATE(2),
    ;
    private final Integer code;

    @JsonCreator
    public static MusicAccessType of(Integer code) {
        return IEnum.of(values(), code);
    }

}
