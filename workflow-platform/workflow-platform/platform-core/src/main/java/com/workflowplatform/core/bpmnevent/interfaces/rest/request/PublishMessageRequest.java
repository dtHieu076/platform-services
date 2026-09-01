package com.workflowplatform.core.bpmnevent.interfaces.rest.request;

import java.time.Duration;
import java.util.Map;

public record PublishMessageRequest(
        String name,
        String correlationKey,
        String messageId,
        Duration timeToLive,
        Map<String, Object> variables) {
}
