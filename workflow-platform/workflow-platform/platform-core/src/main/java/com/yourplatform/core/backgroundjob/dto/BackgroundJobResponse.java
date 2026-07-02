package com.yourplatform.core.backgroundjob.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackgroundJobResponse {
    private UUID id;
    private String jobType;
    private String status;
    private Map<String, Object> result;
    private String errorMessage;
    private OffsetDateTime createdAt;
    private OffsetDateTime completedAt;
}
