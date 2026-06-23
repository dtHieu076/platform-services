package com.reportplatform.core.infrastructure.security.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Facade hạ tầng — sinh raw API key dùng chung cho Provider và Consumer.
 *
 * - Độ dài 40 ký tự base62 (~238 bit entropy) — vượt mức tối thiểu 32 ký tự
 * theo đề xuất trong spec.
 * - 12 ký tự đầu dùng làm apiKeyPrefix (lưu plaintext trong DB) để admin
 * tra cứu/hiển thị nhanh mà không cần lưu toàn bộ raw key.
 * - Dùng SecureRandom (CSPRNG), không dùng java.util.Random thường.
 */
@Component
public class ApiKeyGenerator {

    private static final String BASE62_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private static final int KEY_LENGTH = 40;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Sinh một raw API key mới, ngẫu nhiên, đủ entropy để dùng làm bí mật
     * xác thực (Provider/Consumer API Key).
     */
    public String generate() {
        StringBuilder sb = new StringBuilder(KEY_LENGTH);
        for (int i = 0; i < KEY_LENGTH; i++) {
            int index = secureRandom.nextInt(BASE62_ALPHABET.length());
            sb.append(BASE62_ALPHABET.charAt(index));
        }
        return sb.toString();
    }
}