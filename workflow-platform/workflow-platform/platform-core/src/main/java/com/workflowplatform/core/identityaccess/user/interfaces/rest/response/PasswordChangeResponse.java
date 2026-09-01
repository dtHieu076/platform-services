package com.workflowplatform.core.identityaccess.user.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record PasswordChangeResponse(
        UUID userId,
        Instant changedAt,
        String message) {
}
