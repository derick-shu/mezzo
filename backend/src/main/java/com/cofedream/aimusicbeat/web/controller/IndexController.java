package com.cofedream.aimusicbeat.web.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Home
 * @date : 2025-06-14
 * @ignore
 */
@RequiredArgsConstructor
@RestController
public class IndexController {
    private final ConfigurableEnvironment environment;

    /**
     * Home endpoint, returns application name
     */
    @RequestMapping("/")
    public String index() {
        return environment.getProperty("spring.application.name");
    }
}

