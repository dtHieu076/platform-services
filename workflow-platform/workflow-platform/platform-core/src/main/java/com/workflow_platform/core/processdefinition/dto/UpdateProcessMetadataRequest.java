package com.workflow_platform.core.processdefinition.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProcessMetadataRequest {
    private String description;
    private List<String> tags;
}