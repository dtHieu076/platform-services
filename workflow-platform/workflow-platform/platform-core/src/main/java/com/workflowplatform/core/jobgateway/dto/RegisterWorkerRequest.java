package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterWorkerRequest {
    private String workerId;
    private List<String> topicNames;
    private Integer maxJobs;
    private Integer jobTimeoutMs;
    private Map<String, Object> metadata;
}
