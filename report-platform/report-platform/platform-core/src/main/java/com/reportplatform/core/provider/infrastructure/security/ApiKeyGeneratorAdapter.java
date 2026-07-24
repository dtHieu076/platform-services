package com.reportplatform.core.provider.infrastructure.security;

import com.reportplatform.core.provider.application.port.out.ApiKeyGenerator;

import java.util.Objects;

/**
 * Adapter dùng {@link com.reportplatform.core.platform.security.crypto.ApiKeyGenerator}
 * ở tầng platform để sinh key (rawKey + prefix12).
 *
 * <p>Class {@code com.reportplatform.core.platform.security.crypto.ApiKeyGenerator}
 * BẮT BUỘC expose:
 * <pre>
 *   record GeneratedKey(String rawKey, String prefix) {}
 *   GeneratedKey generate();
 * </pre>
 *
 * <p>Trong file này platform class được reference bằng fully-qualified name để
 * tránh collision với port cùng tên (đã import).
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
