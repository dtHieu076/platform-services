package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.TopicLookupPort;

public final class TopicLookupAdapter implements TopicLookupPort { public String topicName(java.util.UUID topicId){return topicId == null ? null : topicId.toString();} }
