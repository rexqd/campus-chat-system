package com.example.common;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 一次性、短时有效的验证码存储。生产环境多实例部署时应替换为 Redis。 */
@Component
public class CaptureConfig {
    private static final long TTL_SECONDS = 300;
    private static final Map<String, CaptchaEntry> CAPTCHAS = new ConcurrentHashMap<>();

    public static void put(String key, String value) {
        cleanupExpired();
        CAPTCHAS.put(key, new CaptchaEntry(value, Instant.now().plusSeconds(TTL_SECONDS)));
    }

    /** 读取即删除，防止同一验证码重放。 */
    public static String consume(String key) {
        CaptchaEntry entry = CAPTCHAS.remove(key);
        if (entry == null || entry.expiresAt.isBefore(Instant.now())) {
            return null;
        }
        return entry.value;
    }

    private static void cleanupExpired() {
        Instant now = Instant.now();
        CAPTCHAS.entrySet().removeIf(entry -> entry.getValue().expiresAt.isBefore(now));
    }

    private static class CaptchaEntry {
        private final String value;
        private final Instant expiresAt;

        private CaptchaEntry(String value, Instant expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }
}
