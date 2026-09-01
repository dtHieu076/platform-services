package com.workflowplatform.core.processdefinition.application.query;

import java.util.UUID;

public record DiffProcessDefinitionVersionsQuery(
    UUID processDefinitionId, 
    int fromVersion, 
    int toVersion
) {}
