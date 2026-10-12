package com.workflowplatform.core.identityaccess.user.dto.response;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String email,
    String displayName,
    Set<String> roles,
    Set<UUID> teamScopeIds,
    boolean disabled,
    Instant createdAt,
    Instant updatedAt,
    Instant lastLoginAt) {}
