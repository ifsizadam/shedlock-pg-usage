package com.ifsizadam.lockdemo.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/dummy")
public class DummyController {

    @GetMapping("/ping")
    public Map<String, Object> ping() {
        log.info("dummy ping çağrıldı");
        return Map.of(
                "message", "pong",
                "timestamp", LocalDateTime.now()
        );
    }
}
