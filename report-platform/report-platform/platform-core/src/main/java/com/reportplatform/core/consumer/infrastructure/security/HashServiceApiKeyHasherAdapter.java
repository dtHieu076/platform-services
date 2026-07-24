package com.reportplatform.core.consumer.infrastructure.security;

import com.reportplatform.core.consumer.application.port.out.ApiKeyHasher;
import com.reportplatform.core.consumer.domain.model.ApiKeyHash;
import com.reportplatform.core.platform.security.crypto.HashService;

import java.util.Objects;

public final class HashServiceApiKeyHasherAdapter implements ApiKeyHasher {

    private final HashService hashService;

    public HashServiceApiKeyHasherAdapter(HashService hashService) {
        this.hashService = Objects.requireNonNull(hashService);
    }

    @Override public ApiKeyHash hash(String raw) {
        Objects.requireNonNull(raw, "raw");
        return ApiKeyHash.of(hashService.hash(raw));
    }
    @Override public boolean matches(String raw, ApiKeyHash hash) {
        if (raw == null || hash == null) return false;
        return hashService.matches(raw, hash.value());
    }
}
