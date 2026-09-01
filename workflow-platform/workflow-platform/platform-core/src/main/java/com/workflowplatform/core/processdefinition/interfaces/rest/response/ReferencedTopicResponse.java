package com.workflowplatform.core.processdefinition.interfaces.rest.response;

public record ReferencedTopicResponse(java.util.UUID topicId, String topicName, int serviceCount, int onlineServiceCount, java.time.Instant firstSeenAt) {}
