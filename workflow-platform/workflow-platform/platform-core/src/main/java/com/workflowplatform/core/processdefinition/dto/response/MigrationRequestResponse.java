package com.workflowplatform.core.processdefinition.dto.response;

import java.util.UUID;

public record MigrationRequestResponse(UUID backgroundJobId, String status) {}
