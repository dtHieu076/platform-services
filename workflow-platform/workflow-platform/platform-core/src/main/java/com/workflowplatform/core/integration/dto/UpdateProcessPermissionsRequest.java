package com.workflowplatform.core.integration.dto;

import lombok.Data;
import java.util.List;
import java.util.UUID;

@Data
public class UpdateProcessPermissionsRequest {
    private List<UUID> processDefinitionIds;
}