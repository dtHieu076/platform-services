package com.workflowplatform.core.inboundwebhook.dto.response;

public record WebhookStatsResponse(
    long totalLast24h,
    long successLast24h,
    long failedLast24h,
    long rejectedLast24h,
    double successRate) {}
