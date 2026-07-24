package com.workflowplatform.core.topic.dto;

import lombok.*;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicResponse {
    private UUID id;
    private String name;
    private String description;
    private String ownerTeamName;
    private Integer lockTimeoutMs;
    private Integer retryMaxCount;
    private Integer usedByProcessCount;
}
