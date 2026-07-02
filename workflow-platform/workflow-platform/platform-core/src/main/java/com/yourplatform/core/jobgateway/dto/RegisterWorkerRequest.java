package com.yourplatform.core.jobgateway.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterWorkerRequest {
    private String workerId;
    private List<String> topicNames;
    private Integer maxJobs;
    private Integer jobTimeoutMs;
}
