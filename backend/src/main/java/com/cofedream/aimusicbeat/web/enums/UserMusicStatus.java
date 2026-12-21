package com.cofedream.aimusicbeat.web.enums;

import com.cofedream.aimusicbeat.core.enums.IEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @date : 2025-06-21
 */
@Getter
@RequiredArgsConstructor
public enum UserMusicStatus implements IEnum {
    /**
     * Parsing
     */
    PARSING(0),
    /**
     * Parse completed
     */
    PARSE_COMPLETED(1),
    /**
     * Parse failed
     */
    FAILED(2),
    ;

    private final Integer code;

}
