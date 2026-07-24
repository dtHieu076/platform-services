package com.workflowplatform.core.topic;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.topic.dto.TopicResponse;
import com.workflowplatform.core.topic.dto.UpdateTopicConfigRequest;

import java.util.UUID;

/**
 * Service contract for Topic (Job Type) use cases (UC-30, UC-31).
 * Implementation only affects jobs activated after the config is saved (see spec note).
 */
public interface TopicService {

    // List topics with search and owner-team filter
    PageResponse<TopicResponse> list(String environment, Integer page, Integer pageSize, String search, UUID ownerTeamId);

    // UC-30 / UC-31: upsert retry_max_count, retry backoff strategy and lock_timeout_ms for a topic
    TopicResponse updateConfig(String environment, UUID id, UpdateTopicConfigRequest request);
}
