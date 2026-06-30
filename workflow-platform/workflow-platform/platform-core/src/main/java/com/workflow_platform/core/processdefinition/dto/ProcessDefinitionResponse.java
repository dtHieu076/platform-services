package com.workflow_platform.core.processdefinition.dto;

import lombok.Value;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Value
public class ProcessDefinitionResponse {
    UUID id;
    String camundaProcessKey;
    String name;
    String description;
    String status;
    int latestVersion;
    UUID ownerTeamId;
    String ownerTeamName;
    List<String> tags;
    ZonedDateTime createdAt;
}
