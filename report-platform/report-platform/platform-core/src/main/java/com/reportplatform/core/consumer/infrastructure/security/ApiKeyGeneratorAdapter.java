package com.reportplatform.core.consumer.infrastructure.security;

import com.reportplatform.core.consumer.application.port.out.ApiKeyGenerator;

import java.util.Objects;

/**
 * Adapter dùng {@link com.reportplatform.core.platform.security.crypto.ApiKeyGenerator}.
 * Class platform BẮT BUỘC có:
 *   record GeneratedKey(String rawKey, String prefix) {}
 *   GeneratedKey generate();
 */
public final class ApiKeyGeneratorAdapter implements ApiKeyGenerator {

    private final com.reportplatform.core.platform.security.crypto.ApiKeyGenerator platformGenerator;

    public ApiKeyGeneratorAdapter(
            com.reportplatform.core.platform.security.crypto.ApiKeyGenerator platformGenerator) {
        this.platformGenerator = Objects.requireNonNull(platformGenerator);
    }

    @Override
    public GeneratedApiKey generate() {
        com.reportplatform.core.platform.security.crypto.ApiKeyGenerator.GeneratedKey g =
                platformGenerator.generate();
        return new GeneratedApiKey(g.rawKey(), g.prefix());
    }
}
