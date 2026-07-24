package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeployProcessDefinitionRequest {
    private String name;
    private String description;

    @NotNull(message = "Owner team is required")
    private UUID ownerTeamId;

    private List<String> tags;
    private String migrationPolicy; // keep_old | migrate
    private String changeSummary;
    private String deploySource; // manual | cicd
}
