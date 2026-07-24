package com.reportplatform.core.admin.interfaces.rest.dto.response;

import com.reportplatform.core.admin.domain.model.AdminRole;

import java.time.Instant;
import java.util.UUID;

public record LoginResponse(
        UUID adminId, String username, AdminRole role,
        String accessToken, Instant expiresAt
) {}
