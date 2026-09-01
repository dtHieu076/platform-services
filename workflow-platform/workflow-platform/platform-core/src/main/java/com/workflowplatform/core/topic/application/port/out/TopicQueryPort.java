package com.workflowplatform.core.topic.application.port.out;

import com.workflowplatform.core.topic.application.query.GetTopicByIdQuery;
import com.workflowplatform.core.topic.application.query.ListTopicsQuery;
import com.workflowplatform.core.topic.application.query.LookupTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicDetailView;
import com.workflowplatform.core.topic.application.view.TopicLookupView;
import com.workflowplatform.core.topic.application.view.TopicPageView;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface TopicQueryPort {
    TopicPageView list(UUID environmentId, ListTopicsQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds);
    Optional<TopicDetailView> getById(UUID environmentId, GetTopicByIdQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds);
    List<TopicLookupView> lookup(UUID environmentId, LookupTopicsQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds);
}
