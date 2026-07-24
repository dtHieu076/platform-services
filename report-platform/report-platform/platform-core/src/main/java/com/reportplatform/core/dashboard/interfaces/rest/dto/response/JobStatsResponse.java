package com.reportplatform.core.dashboard.interfaces.rest.dto.response;

public record JobStatsResponse(
        long totalJobs, long submitted, long resolvingData, long rendering,
        long completed, long failed, long cancelled, long deadLetter
) {}
