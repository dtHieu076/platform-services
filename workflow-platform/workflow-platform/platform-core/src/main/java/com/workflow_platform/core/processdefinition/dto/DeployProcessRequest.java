package com.workflow_platform.core.processdefinition.dto;

import lombok.Value;
import java.util.List;
import java.util.UUID;

@Value
public class DeployProcessRequest {
    String name;
    String description;
    UUID ownerTeamId;
    List<String> tags;
    String migrationPolicy;
    String changeSummary;
    String deploySource;
}
