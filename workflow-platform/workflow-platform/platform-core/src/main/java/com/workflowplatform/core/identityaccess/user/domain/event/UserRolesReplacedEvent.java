package com.workflowplatform.core.identityaccess.user.domain.event;

public record UserRolesReplacedEvent(java.util.UUID userId, java.util.Set<String> beforeRoles, java.util.Set<String> afterRoles, java.time.Instant occurredAt) {}
