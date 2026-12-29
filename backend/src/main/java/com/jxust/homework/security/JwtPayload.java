package com.jxust.homework.security;

/**
 * JWT 载荷（仅保留业务需要的字段）
 */
public record JwtPayload(Long userId, String role, long expireAt) {
}