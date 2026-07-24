package com.reportplatform.core.tenant.interfaces.rest.dto.request;

import com.reportplatform.core.tenant.domain.model.TenantStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * NOTE: TenantStatus enum ở đây được dùng như "string identifier" khi bind
 * từ JSON — không phá §6 R5 vì enum là VO nhẹ, không phải Aggregate/Entity.
 */
public record UpdateTenantStatusRequest(
        @NotNull TenantStatus newStatus,
        @Size(max = 500) String reason
) {}
