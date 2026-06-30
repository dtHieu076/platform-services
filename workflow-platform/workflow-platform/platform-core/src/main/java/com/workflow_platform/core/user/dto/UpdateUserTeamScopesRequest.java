package com.workflow_platform.core.user.dto;

import lombok.*;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserTeamScopesRequest {
    @NotEmpty(message = "Team IDs list must not be empty")
    private List<UUID> teamIds;
}