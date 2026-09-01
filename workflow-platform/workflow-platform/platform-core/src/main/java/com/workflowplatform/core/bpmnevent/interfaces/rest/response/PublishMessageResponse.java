package com.workflowplatform.core.bpmnevent.interfaces.rest.response;

import java.time.Instant;

public record PublishMessageResponse(String messageId, Instant publishedAt) {
}
