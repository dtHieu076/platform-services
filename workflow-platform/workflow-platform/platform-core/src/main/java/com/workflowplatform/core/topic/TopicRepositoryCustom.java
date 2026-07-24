package com.workflowplatform.core.topic;

import com.workflowplatform.core.topic.dto.TopicResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

/** Custom fragment for TopicRepository. */
public interface TopicRepositoryCustom {

    /** UC-topics-list: search by name/description with optional owner-team filter. */
    Page<TopicEntity> searchTopics(UUID environmentId, String search, UUID ownerTeamId, Pageable pageable);

    /** Maps a TopicEntity into the response DTO, enriching owner team name and its retry/timeout config. */
    TopicResponse toResponse(TopicEntity entity);

    /** Filters the given topic ids to only those that actually exist within the environment (UC-35 validation). */
    List<UUID> findExistingIdsIn(UUID environmentId, List<UUID> topicIds);
}
