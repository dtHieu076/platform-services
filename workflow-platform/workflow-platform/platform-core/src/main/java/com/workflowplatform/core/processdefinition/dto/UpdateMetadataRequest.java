package com.workflowplatform.core.processdefinition.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateMetadataRequest {
    private String description;
    private List<String> tags;
}
