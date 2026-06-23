package com.reportplatform.core.sharepermission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrantSharePermissionRequest {

    @NotNull(message = "ownerTenantId is required")
    private UUID ownerTenantId;

    @NotNull(message = "targetTenantId is required")
    private UUID targetTenantId;

    @NotBlank(message = "reportCode is required")
    private String reportCode;

    private Instant expiresAt;
}
