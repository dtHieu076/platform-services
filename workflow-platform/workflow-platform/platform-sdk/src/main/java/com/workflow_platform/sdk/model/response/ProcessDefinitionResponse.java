package com.workflow_platform.sdk.model.response;

import lombok.Value;
import java.time.ZonedDateTime;
import java.util.List;

@Value
public class ProcessDefinitionResponse {
    String id;
    String camundaProcessKey;
    String name;
    String status;
    int latestVersion;
    List<String> tags;
    ZonedDateTime createdAt;
}
