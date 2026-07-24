package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HeartbeatRequest {
    private String workerId;
    private List<Long> activeJobKeys;
    private Map<String, Object> metadata;
}
