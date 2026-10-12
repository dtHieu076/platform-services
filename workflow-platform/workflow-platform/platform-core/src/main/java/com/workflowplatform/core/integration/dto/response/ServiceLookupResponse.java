package com.workflowplatform.core.integration.dto.response;

import java.util.UUID;

public record ServiceLookupResponse(
    UUID id, String name, String displayName, String status, String connectionStatus) {}
