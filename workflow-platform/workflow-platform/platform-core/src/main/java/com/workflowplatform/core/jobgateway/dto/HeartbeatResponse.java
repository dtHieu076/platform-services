package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HeartbeatResponse {
    private Boolean acknowledged;
    private Integer extendedDeadlinesCount;
    private Instant serverTimestamp;
    private Boolean requiresReregister;
}
