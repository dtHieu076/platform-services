package com.workflowplatform.core.identityaccess.user.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record UserDetailResponse(
    UUID id,
    String email,
    String displayName,
    Set<String> roles,
    Set<UUID> teamScopeIds,
    Map<UUID, String> teamNames,
    boolean disabled,
    Instant createdAt,
    Instant updatedAt,
    Instant lastLoginAt) {}
