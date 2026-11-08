package com.workflowplatform.core.identityaccess.authentication.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SwitchOrganizationRequest(@NotNull(message = "organizationId is required") UUID organizationId) {
}