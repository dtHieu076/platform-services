package com.workflowplatform.core.user.dto;

import lombok.*;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTeamScopesRequest {
    private List<UUID> teamIds;
}
