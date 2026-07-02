package com.yourplatform.core.jobgateway.dto;

import lombok.*;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThrowBpmnErrorResponse {
    private Long jobKey;
    private String status;
    private String errorCode;
    private OffsetDateTime thrownAt;
}
