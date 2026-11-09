package com.workflowplatform.core.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class IncidentContracts {

    private IncidentContracts() {
    }

    // ============================================================
    // REQUESTS
    // ============================================================

    public record AddIncidentCommentRequest(
            @NotBlank(message = "Comment content is required") @Size(max = 2000, message = "Comment must not exceed 2000 characters") String content) {
    }

    public record BulkRetryIncidentRequest(
            String status,
            UUID processDefinitionId,
            UUID topicId,
            String incidentType,
            Instant createdAfter,
            Instant createdBefore,
            String note) {
    }

    public record ListIncidentsRequest(
            Integer page,
            Integer pageSize,
            String status,
            UUID processDefinitionId,
            UUID topicId,
            String incidentType,
            Instant createdAfter,
            Instant createdBefore,
            String sortBy,
            String sortDir,
            UUID lockedByServiceId) {

        public static final int DEFAULT_PAGE = 1;
        public static final int DEFAULT_PAGE_SIZE = 20;
        public static final String DEFAULT_SORT_BY = "createdAt";
        public static final String DEFAULT_SORT_DIR = "desc";

        public int safePage() {
            return page == null || page < 1 ? DEFAULT_PAGE : page;
        }

        public int safePageSize() {
            return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
        }

        public String safeSortBy() {
            return sortBy == null || sortBy.isBlank() ? DEFAULT_SORT_BY : sortBy;
        }

        public String safeSortDir() {
            return sortDir == null || sortDir.isBlank() ? DEFAULT_SORT_DIR : sortDir;
        }
    }

    public record LookupIncidentsRequest(String search, Integer limit) {
        public int safeLimit() {
            return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
        }
    }

    public record ResolveIncidentRequest(
            @NotBlank(message = "Resolution note is required") @Size(min = 10, max = 2000, message = "Resolution note must be at least 10 characters") String resolutionNote) {
    }

    public record RetryIncidentRequest(String note) {
    }

    // ============================================================
    // RESPONSES
    // ============================================================

    public record BulkRetryIncidentResponse(
            String mode, Integer matchedCount, Integer affectedCount, UUID backgroundJobId) {
    }

    public record IncidentCommentResponse(
            UUID id,
            UUID incidentId,
            String content,
            UUID createdBy,
            String createdByName,
            Instant createdAt) {
    }

    public record IncidentDetailResponse(
            UUID id,
            Long zeebeIncidentKey,
            UUID processInstanceId,
            String processKey,
            String topicName,
            Long elementInstanceKey,
            String elementId,
            String elementName,
            String incidentType,
            String incidentMessage,
            String status,
            Integer retryAttempts,
            Instant lastRetryAt,
            Instant resolvedAt,
            String resolvedByName,
            String resolutionNote,
            List<IncidentCommentResponse> comments,
            RelatedJobResponse relatedJob,
            Instant createdAt) {

        public IncidentDetailResponse {
            comments = comments == null ? List.of() : List.copyOf(comments);
        }
    }

    public record IncidentListItemResponse(
            UUID id,
            Long zeebeIncidentKey,
            UUID processInstanceId,
            String processKey,
            String processName,
            String topicName,
            String elementName,
            String incidentType,
            String incidentMessage,
            String status,
            Integer retryAttempts,
            Instant lastRetryAt,
            Instant resolvedAt,
            String resolvedByName,
            String resolutionNote,
            Instant createdAt) {
    }

    public record IncidentLookupResponse(
            UUID incidentId, String incidentType, String status, Instant createdAt) {
    }

    public record IncidentPageResponse(
            List<IncidentListItemResponse> items, long totalItems, int page, int pageSize) {

        public IncidentPageResponse {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record RelatedJobResponse(
            UUID jobId, Long zeebeJobKey, String topicName, String status, String workerInstanceId) {
    }

    public record ResolveIncidentResponse(
            UUID incidentId, String status, Instant resolvedAt, UUID resolvedBy) {
    }

    public record RetryIncidentResponse(UUID incidentId, Integer retryAttempts, Instant lastRetryAt) {
    }
}