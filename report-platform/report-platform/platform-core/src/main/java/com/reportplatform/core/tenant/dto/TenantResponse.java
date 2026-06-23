package com.reportplatform.core.tenant.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.tenant.TenantEntity;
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
public class TenantResponse {
    private UUID id;
    private String tenantCode;
    private String name;
    private String description;
    private TenantEntity.TenantStatus status;
    private Instant createdAt;
    private Instant updatedAt;
}
