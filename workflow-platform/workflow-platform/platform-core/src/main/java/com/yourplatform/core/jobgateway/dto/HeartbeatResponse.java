package com.yourplatform.core.jobgateway.dto;

import lombok.*;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HeartbeatResponse {
    private Boolean acknowledged;
    private Integer extendedDeadlinesCount;
    private OffsetDateTime serverTimestamp;
    private Boolean requiresReregister;
}
