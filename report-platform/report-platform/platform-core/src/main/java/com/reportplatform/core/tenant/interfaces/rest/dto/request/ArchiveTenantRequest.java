package com.reportplatform.core.tenant.interfaces.rest.dto.request;

import jakarta.validation.constraints.Size;

public record ArchiveTenantRequest(
    @Size(max=500)
    String reason
) {
} 