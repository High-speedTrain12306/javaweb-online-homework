package com.jxust.homework.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量 JWT 工具（HS256），仅依赖 JDK，不引入额外 JWT 第三方库。
 * 载荷格式：{"sub":用户ID,"role":"角色","iat":签发时间,"exp":过期时间}
 */
@Component
public class JwtUtil {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Pattern P_SUB = Pattern.compile("\"sub\"\\s*:\\s*(\\d+)");
    private static final Pattern P_EXP = Pattern.compile("\"exp\"\\s*:\\s*(\\d+)");
    private static final Pattern P_ROLE = Pattern.compile("\"role\"\\s*:\\s*\"([A-Z]+)\"");

    private final byte[] secret;
    private final long expireHours;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expire-hours:2}") long expireHours) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expireHours = expireHours;
    }

    /**
     * 生成 token
     */
    public String generateToken(Long userId, String role) {
        long now = System.currentTimeMillis() / 1000;
        long exp = now + expireHours * 3600;
        String header = ENCODER.encodeToString(HEADER.getBytes(StandardCharsets.UTF_8));
        String payloadJson = "{\"sub\":" + userId + ",\"role\":\"" + role + "\",\"iat\":" + now + ",\"exp\":" + exp + "}";
        String payload = ENCODER.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        String content = header + "." + payload;
        try {
            String signature = ENCODER.encodeToString(hmac(content));
            return content + "." + signature;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("生成 token 失败", e);
        }
    }

    /**
     * 校验并解析 token，失败或过期返回 null
     */
    public JwtPayload parseToken(String token) {
        if (token == null) {
            return null;
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            String content = parts[0] + "." + parts[1];
            byte[] expected = hmac(content);
            byte[] actual = ENCODER.encodeToString(expected).getBytes(StandardCharsets.UTF_8);
            if (!MessageDigest.isEqual(actual, parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            String json = new String(DECODER.decode(parts[1]), StandardCharsets.UTF_8);
            Matcher mSub = P_SUB.matcher(json);
            Matcher mExp = P_EXP.matcher(json);
            Matcher mRole = P_ROLE.matcher(json);
            if (!mSub.find() || !mExp.find() || !mRole.find()) {
                return null;
            }
            long exp = Long.parseLong(mExp.group(1));
            if (System.currentTimeMillis() / 1000 > exp) {
                return null;
            }
            return new JwtPayload(Long.parseLong(mSub.group(1)), mRole.group(1), exp);
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] hmac(String content) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
    }
}