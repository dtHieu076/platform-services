package com.reportplatform.core.provider.application.port.out;

/**
 * Port sinh API key mới. Trả về raw key (client thấy đúng 1 lần) + prefix để lưu tra cứu.
 */
public interface ApiKeyGenerator {
    GeneratedApiKey generate();

    /** rawKey format: {prefix12}.{secret}. Prefix = 12 ký tự đầu. */
    record GeneratedApiKey(String rawKey, String prefix) {}
}
