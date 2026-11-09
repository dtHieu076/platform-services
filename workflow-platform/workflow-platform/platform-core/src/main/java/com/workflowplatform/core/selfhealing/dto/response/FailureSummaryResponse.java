package com.workflowplatform.core.selfhealing.dto.response;

/**
 * Aggregated counts cho dashboard stat card ở Failure Inbox.
 *
 * <p>Được tính server-side để chính xác toàn bộ failures trong env,
 * không phụ thuộc page hiện tại của list.
 */
public record FailureSummaryResponse(
        long pendingApproval,
        long investigating,
        long resolved24h,
        double mttr24hSeconds) {
}