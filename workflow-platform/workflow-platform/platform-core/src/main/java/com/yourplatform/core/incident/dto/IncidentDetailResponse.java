package com.yourplatform.core.incident.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentDetailResponse {
    private UUID id;
    private Long zeebeIncidentKey;
    private UUID processInstanceId;
    private String processKey;
    private String topicName;
    private Long elementInstanceKey;
    private String elementId;
    private String elementName;
    private String incidentType;
    private String incidentMessage;
    private String status;
    private Integer retryAttempts;
    private OffsetDateTime lastRetryAt;
    private OffsetDateTime resolvedAt;
    private String resolvedByName;
    private String resolutionNote;
    private List<CommentItem> comments;
    private RelatedJob relatedJob;
    private OffsetDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommentItem {
        private UUID id;
        private String comment;
        private String commentedBy;
        private OffsetDateTime createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RelatedJob {
        private UUID jobId;
        private Long zeebeJobKey;
        private String status;
        private Integer retryRemaining;
        private String errorMessage;
        private String errorDetails;
    }
}
