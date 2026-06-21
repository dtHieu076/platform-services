package com.reportplatform.core.sharepermission.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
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
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SharePermissionResponse {
    private UUID id;
    private UUID ownerTenantId;
    private UUID targetTenantId;
    private String reportCode;
    private Instant expiresAt;
    private Instant createdAt;
}
