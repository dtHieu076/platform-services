package com.workflowplatform.core.processdefinition.application.view;

public record ReferencedTopicView(java.util.UUID topicId, String topicName, int serviceCount, int onlineServiceCount, java.time.Instant firstSeenAt) {}
