package com.workflowplatform.core.identityaccess.authentication.application.view;

import java.time.Instant;
import java.util.UUID;

public record AuthenticationAccountView(
        UUID id,
        String email,
        String displayName,
        String passwordHash,
        String status,
        boolean mustChangePassword,
        Instant deletedAt) {
}