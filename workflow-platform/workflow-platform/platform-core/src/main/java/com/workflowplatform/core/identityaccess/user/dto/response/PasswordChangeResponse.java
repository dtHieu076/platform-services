package com.workflowplatform.core.identityaccess.user.dto.response;

import java.time.Instant;
import java.util.UUID;

public record PasswordChangeResponse(UUID userId, Instant changedAt, String message) {}
