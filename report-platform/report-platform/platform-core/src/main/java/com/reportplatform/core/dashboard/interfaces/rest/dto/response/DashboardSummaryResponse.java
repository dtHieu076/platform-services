package com.reportplatform.core.dashboard.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DashboardSummaryResponse(
        UUID tenantId,
        Instant fromTime,
        Instant toTime,
        JobStatsResponse jobStats,
        TenantStatsResponse tenantStats,   // nullable
        Instant generatedAt
) {}
