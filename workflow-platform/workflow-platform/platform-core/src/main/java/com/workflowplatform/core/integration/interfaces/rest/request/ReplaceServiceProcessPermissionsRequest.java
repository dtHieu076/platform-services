package com.workflowplatform.core.integration.interfaces.rest.request;

import java.util.Set;
import java.util.UUID;

public record ReplaceServiceProcessPermissionsRequest(
    Set<UUID> processDefinitionIds, String reason) {}
