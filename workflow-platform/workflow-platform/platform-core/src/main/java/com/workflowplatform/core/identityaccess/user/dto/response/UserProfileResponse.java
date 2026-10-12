package com.workflowplatform.core.identityaccess.user.dto.response;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserProfileResponse(
    UUID id,
    String email,
    String displayName,
    Set<String> roles,
    Set<UUID> teamScopeIds,
    Instant lastLoginAt) {}
