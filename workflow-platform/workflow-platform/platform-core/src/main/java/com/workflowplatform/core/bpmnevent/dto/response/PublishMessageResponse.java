package com.workflowplatform.core.bpmnevent.dto.response;

import java.time.Instant;

public record PublishMessageResponse(String messageId, Instant publishedAt) {}
