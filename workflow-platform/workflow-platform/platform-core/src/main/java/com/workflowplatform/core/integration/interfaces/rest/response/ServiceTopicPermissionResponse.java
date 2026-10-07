package com.workflowplatform.core.integration.interfaces.rest.response;
import java.time.Instant;
import java.util.UUID;
public record ServiceTopicPermissionResponse(UUID id, UUID serviceId, UUID topicId, String topicName, Instant grantedAt, UUID grantedBy, Instant revokedAt, UUID revokedBy) {}
