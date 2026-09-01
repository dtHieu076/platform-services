package com.workflowplatform.core.notification.infrastructure.security;

import com.workflowplatform.core.notification.application.port.out.NotificationTokenGeneratorPort;
import java.security.SecureRandom;
import java.util.Base64;

public final class NotificationTokenGeneratorAdapter implements NotificationTokenGeneratorPort {
    private final SecureRandom random = new SecureRandom();

    @Override
    public String generateSecret(int length) {
        byte[] bytes = new byte[Math.max(16, length)];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
