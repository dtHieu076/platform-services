package com.reportplatform.core.provider.application.port.out;

import com.reportplatform.core.provider.domain.model.ApiKeyHash;

/**
 * Port hash + so khớp API key. Impl dùng SHA-256/HMAC.
 */
public interface ApiKeyHasher {
    ApiKeyHash hash(String rawKey);
    boolean matches(String rawKey, ApiKeyHash hash);
}
