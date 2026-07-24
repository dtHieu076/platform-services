package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangeOwnerRequest {
    private UUID ownerTeamId;
}
