package com.cofedream.aimusicbeat.web.controller;

import jakarta.annotation.security.PermitAll;
import com.cofedream.aimusicbeat.task.constants.ChannelName;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @date : 2025-06-24
 * @ignore
 */
@Slf4j
@RequiredArgsConstructor
@PermitAll
@RestController
@RequestMapping("/test/consumer")
public class TestConsumerController {

    private final StringRedisTemplate stringRedisTemplate;

    @RequestMapping("/image-recognition")
    public void imageRecognition(String data) {
        stringRedisTemplate.convertAndSend(ChannelName.IMAGE_RECOGNITION, data);
        return;
    }

}
