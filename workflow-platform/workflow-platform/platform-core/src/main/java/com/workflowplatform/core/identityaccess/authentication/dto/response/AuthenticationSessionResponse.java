package com.workflowplatform.core.identityaccess.authentication.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Response nội bộ của flow login / refresh.
 *
 * <p>{@code rawRefreshToken} chỉ tồn tại để controller set cookie HttpOnly;
 * {@link JsonIgnore} ngăn Jackson serialize nó ra HTTP body.
 */
public record AuthenticationSessionResponse(
    String accessToken,
    Instant accessTokenExpiresAt,
    @JsonIgnore String rawRefreshToken,
    Instant refreshTokenExpiresAt,
    UUID userId,
    String email,
    String displayName,
    Set<String> roles,
    Set<UUID> teamIds,
    boolean mustChangePassword) {}
