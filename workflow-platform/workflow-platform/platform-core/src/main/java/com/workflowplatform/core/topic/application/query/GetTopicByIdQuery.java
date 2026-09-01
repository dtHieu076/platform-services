package com.workflowplatform.core.topic.application.query;

import java.util.UUID;

public record GetTopicByIdQuery(String environment, UUID topicId) {
}
