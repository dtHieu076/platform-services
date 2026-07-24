package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThrowBpmnErrorResponse {
    private Long jobKey;
    private String status;
    private String errorCode;
    private Instant thrownAt;
}
