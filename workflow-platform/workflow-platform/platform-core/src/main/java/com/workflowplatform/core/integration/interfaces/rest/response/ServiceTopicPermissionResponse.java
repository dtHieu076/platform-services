package com.workflowplatform.core.integration.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record ServiceTopicPermissionResponse(UUID id, UUID serviceId, String topicName, Instant grantedAt, UUID grantedBy) {}
