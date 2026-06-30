package com.workflow_platform.core.team.dto;

import lombok.Value;
import jakarta.validation.constraints.NotBlank;

@Value
public class CreateTeamRequest {
    @NotBlank(message = "Team name is required")
    String name;
    @NotBlank(message = "Display name is required")
    String displayName;
    String description;
}
