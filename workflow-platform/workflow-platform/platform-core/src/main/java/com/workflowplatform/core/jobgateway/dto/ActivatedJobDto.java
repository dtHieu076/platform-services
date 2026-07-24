package com.workflowplatform.core.jobgateway.dto;

import lombok.*;
import java.time.Instant;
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
    private Instant deadline;
    private Integer retryCount;
}
