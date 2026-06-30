package com.workflow_platform.sdk.model.response;

import lombok.Value;
import java.time.ZonedDateTime;

@Value
public class ProcessInstanceResponse {
    String id;
    String camundaInstanceId;
    String processDefinitionId;
    String processKey;
    String status;
    ZonedDateTime startTime;
}
