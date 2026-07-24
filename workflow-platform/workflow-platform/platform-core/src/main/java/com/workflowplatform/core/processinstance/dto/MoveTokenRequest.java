package com.workflowplatform.core.processinstance.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MoveTokenRequest {
    private Long fromElementInstanceKey;
    private String fromElementId;
    private String toElementId;
    private Boolean cancelCurrentToken;
    private String reason;
    private Boolean confirm;
}
