package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FailJobResponse {
    private Long jobKey;
    private String status;
    private Integer retryRemaining;
    private Boolean incidentCreated;
    private UUID incidentId;
}
