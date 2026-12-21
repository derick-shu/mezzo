package com.cofedream.aimusicbeat.utils;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * @date 2025-06-20
 */
@Slf4j
public class LocalDateTimeTest {
    @Test
    void test1() {
        String str = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));
        log.info("<UNK>:{}", str);
    }
}
