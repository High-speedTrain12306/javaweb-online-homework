package com.jxust.homework.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 应用基础配置
 */
@Configuration
public class AppConfig {

    /**
     * 仅使用 Spring Security Crypto 的 BCrypt 加密能力，不启用整套安全框架
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}