package com.workflowplatform.core.topic.interfaces.rest.response;

import java.util.UUID;

public record TopicLookupResponse(UUID id, String name, String status) {
}
