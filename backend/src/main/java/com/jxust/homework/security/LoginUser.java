package com.jxust.homework.security;

/**
 * 当前请求的登录用户
 */
public record LoginUser(Long id, String role) {
}