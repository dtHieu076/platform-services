package com.reportplatform.core.provider.infrastructure.security;

import com.reportplatform.core.platform.security.crypto.HashService;
import com.reportplatform.core.provider.application.port.out.ApiKeyHasher;
import com.reportplatform.core.provider.domain.model.ApiKeyHash;

import java.util.Objects;

/**
 * Adapter dùng {@link HashService} ở tầng platform (SHA-256/HMAC).
 */
public final class HashServiceApiKeyHasherAdapter implements ApiKeyHasher {

    private final HashService hashService;

    public HashServiceApiKeyHasherAdapter(HashService hashService) {
        this.hashService = Objects.requireNonNull(hashService);
    }

    @Override
    public ApiKeyHash hash(String rawKey) {
        Objects.requireNonNull(rawKey, "rawKey");
        return ApiKeyHash.of(hashService.hash(rawKey));
    }

    @Override
    public boolean matches(String rawKey, ApiKeyHash hash) {
        if (rawKey == null || hash == null) return false;
        return hashService.matches(rawKey, hash.value());
    }
}
