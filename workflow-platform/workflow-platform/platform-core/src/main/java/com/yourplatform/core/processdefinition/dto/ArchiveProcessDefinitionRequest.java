package com.yourplatform.core.processdefinition.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArchiveProcessDefinitionRequest {
    private String reason;
    private Boolean force;
}
