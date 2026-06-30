package com.workflow_platform.core.topic;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface TopicService {
    List<Object> listTopics(Map<String, Object> params);
    Object updateTopicConfig(UUID id, Map<String, Object> request);
}
