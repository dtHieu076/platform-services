package com.workflowplatform.core.integration.interfaces.rest.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record GrantServiceTopicPermissionRequest(@NotNull UUID topicId) {}
