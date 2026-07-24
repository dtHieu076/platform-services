package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FetchJobsRequest {
    private String workerId;
    private List<String> topicNames;
    private Integer maxJobs;
    private Integer jobTimeoutMs;
    private Integer longPollMs;
}
