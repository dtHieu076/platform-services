package com.workflowplatform.core.bpmnevent.application.view;

import java.time.Instant;

public record PublishMessageView(String messageId, Instant publishedAt) {
}
