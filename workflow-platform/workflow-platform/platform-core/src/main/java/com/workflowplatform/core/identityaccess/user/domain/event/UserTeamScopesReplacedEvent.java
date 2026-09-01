package com.workflowplatform.core.identityaccess.user.domain.event;

public record UserTeamScopesReplacedEvent(java.util.UUID userId, java.util.Set<java.util.UUID> beforeTeamIds, java.util.Set<java.util.UUID> afterTeamIds, java.time.Instant occurredAt) {}
