package com.reportplatform.core.consumer.infrastructure.security;

import com.reportplatform.core.consumer.application.port.out.WebhookSecretGenerator;
import com.reportplatform.core.consumer.domain.model.WebhookSecretHash;
import com.reportplatform.core.platform.security.crypto.HashService;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;

/**
 * Sinh 32 bytes ngẫu nhiên → base64url → hash bằng HashService.
 */
public final class SecureRandomWebhookSecretGeneratorAdapter implements WebhookSecretGenerator {

    private static final int SECRET_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final HashService hashService;

    public SecureRandomWebhookSecretGeneratorAdapter(HashService hashService) {
        this.hashService = Objects.requireNonNull(hashService);
    }

    @Override
    public GeneratedSecret generate() {
        byte[] bytes = new byte[SECRET_BYTES];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return new GeneratedSecret(raw, WebhookSecretHash.of(hashService.hash(raw)));
    }
}
