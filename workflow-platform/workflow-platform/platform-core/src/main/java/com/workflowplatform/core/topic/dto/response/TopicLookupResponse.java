package com.workflowplatform.core.topic.dto.response;

import java.util.UUID;

public record TopicLookupResponse(UUID id, String name, String status) {}
