package com.workflow_platform.core.job.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackgroundJobResponse {
    private UUID id;
    private String jobType;
    private String status;
    private String payload;
    private String result;
    private String errorMessage;
    private UUID createdBy;
    private ZonedDateTime createdAt;
    private ZonedDateTime startedAt;
    private ZonedDateTime completedAt;
}