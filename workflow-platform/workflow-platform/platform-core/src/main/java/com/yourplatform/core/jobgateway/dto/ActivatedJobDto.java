package com.yourplatform.core.jobgateway.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivatedJobDto {
    private Long jobKey;
    private String topicName;
    private UUID processInstanceId;
    private String processKey;
    private String elementId;
    private String elementName;
    private Map<String, Object> variables;
    private OffsetDateTime deadline;
    private Integer retryCount;
}
