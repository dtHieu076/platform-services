package com.workflow_platform.core.team.dto;

import lombok.Value;
import java.time.ZonedDateTime;
import java.util.UUID;

@Value
public class TeamResponse {
    UUID id;
    String name;
    String displayName;
    String description;
    ZonedDateTime createdAt;
}
