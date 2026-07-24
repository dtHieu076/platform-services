package com.workflowplatform.core.systemconfig.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportConfigRequest {
    private Boolean includeSecrets;
}
