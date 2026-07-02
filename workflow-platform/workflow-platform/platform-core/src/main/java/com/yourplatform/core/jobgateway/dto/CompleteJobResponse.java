package com.yourplatform.core.jobgateway.dto;

import lombok.*;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompleteJobResponse {
    private Long jobKey;
    private String status;
    private OffsetDateTime completedAt;
}
