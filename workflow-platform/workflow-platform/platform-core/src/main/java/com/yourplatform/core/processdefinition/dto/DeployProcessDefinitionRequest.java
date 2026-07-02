package com.yourplatform.core.processdefinition.dto;

import lombok.*;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeployProcessDefinitionRequest {
    private String name;
    private String description;
    private UUID ownerTeamId;
    private List<String> tags;
    private String migrationPolicy; // keep_old | migrate
    private String changeSummary;
    private String deploySource; // manual | cicd
}
