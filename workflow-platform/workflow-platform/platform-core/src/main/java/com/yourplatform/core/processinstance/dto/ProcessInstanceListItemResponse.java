package com.yourplatform.core.processinstance.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessInstanceListItemResponse {
    private UUID id;
    private Long zeebeProcessInstanceKey;
    private UUID processDefinitionId;
    private String processKey;
    private String processName;
    private Integer processVersion;
    private String businessKey;
    private String status;
    private String startedByType;
    private String startedByName;
    private Integer openIncidentCount;
    private OffsetDateTime startTime;
    private OffsetDateTime endTime;
}
