package com.workflow_platform.core.processinstance.dto;

import lombok.Value;
import java.time.ZonedDateTime;
import java.util.UUID;

@Value
public class ProcessInstanceResponse {
    UUID id;
    String camundaInstanceId;
    UUID processDefinitionId;
    String processKey;
    int processVersion;
    String businessKey;
    String status;
    String startedByType;
    ZonedDateTime startTime;
}
