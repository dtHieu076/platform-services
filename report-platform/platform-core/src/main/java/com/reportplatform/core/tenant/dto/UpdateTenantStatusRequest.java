package com.reportplatform.core.tenant.dto;

import com.reportplatform.core.tenant.TenantEntity;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTenantStatusRequest {

    @NotNull(message = "status is required")
    private TenantEntity.TenantStatus status;

    private String reason;
}
