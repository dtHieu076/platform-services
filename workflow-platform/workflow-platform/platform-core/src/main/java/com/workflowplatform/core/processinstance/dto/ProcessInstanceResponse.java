package com.workflowplatform.core.processinstance.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessInstanceResponse {
    private UUID instanceId;
    private Long zeebeProcessInstanceKey;
    private String processKey;
    private UUID processDefinitionId;
    private Integer processVersion;
    private String businessKey;
    private String status;
    private String startedByType;
    private Instant startTime;
}
