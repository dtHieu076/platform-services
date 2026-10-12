package com.workflowplatform.core.identityaccess.user.dto.response;

import java.time.Instant;
import java.util.UUID;

public record PasswordResetResponse(
    UUID userId,
    String temporaryPassword,
    Instant resetAt,
    boolean mustChangePassword,
    String warning) {}
