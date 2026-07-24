package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompleteJobResponse {
    private Long jobKey;
    private String status;
    private Instant completedAt;
}
