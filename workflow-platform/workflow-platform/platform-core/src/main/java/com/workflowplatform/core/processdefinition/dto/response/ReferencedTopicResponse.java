package com.workflowplatform.core.processdefinition.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ReferencedTopicResponse(
    UUID topicId,
    String topicName,
    int serviceCount,
    int onlineServiceCount,
    Instant firstSeenAt) {}
