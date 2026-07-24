package com.workflowplatform.core.jobgateway.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FailJobRequest {
    private String workerId;
    private String errorMessage;
    private String errorDetails;
    private Long retryBackoffMs;
}
