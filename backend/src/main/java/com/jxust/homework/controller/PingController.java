package com.jxust.homework.controller;

import com.jxust.homework.common.Result;
import org.springframework.boot.SpringBootVersion;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 连通性探测接口：用于验证前后端分离骨架是否打通
 */
@RestController
@RequestMapping("/api")
public class PingController {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @GetMapping("/ping")
    public Result<Map<String, Object>> ping() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", "online-homework");
        data.put("status", "UP");
        data.put("serverTime", LocalDateTime.now().format(FORMATTER));
        data.put("javaVersion", System.getProperty("java.version"));
        data.put("springBootVersion", SpringBootVersion.getVersion());
        return Result.ok(data);
    }
}