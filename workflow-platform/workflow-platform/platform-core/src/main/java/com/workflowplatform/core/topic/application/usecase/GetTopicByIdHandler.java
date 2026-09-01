package com.workflowplatform.core.topic.application.usecase;

import com.workflowplatform.core.topic.application.port.in.GetTopicByIdUseCase;
import com.workflowplatform.core.topic.application.port.out.CurrentTopicActorPort;
import com.workflowplatform.core.topic.application.port.out.TopicEnvironmentPort;
import com.workflowplatform.core.topic.application.port.out.TopicQueryPort;
import com.workflowplatform.core.topic.application.port.out.TopicScopeAuthorizationPort;
import com.workflowplatform.core.topic.application.query.GetTopicByIdQuery;
import com.workflowplatform.core.topic.application.view.TopicDetailView;
import java.util.Objects;

public final class GetTopicByIdHandler implements GetTopicByIdUseCase {
    private final TopicEnvironmentPort environments;
    private final CurrentTopicActorPort currentActor;
    private final TopicScopeAuthorizationPort authorization;
    private final TopicQueryPort topics;

    public GetTopicByIdHandler(TopicEnvironmentPort environments, CurrentTopicActorPort currentActor, TopicScopeAuthorizationPort authorization, TopicQueryPort topics) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.topics = topics;
    }

    @Override
    public TopicDetailView execute(GetTopicByIdQuery query) {
        Objects.requireNonNull(query.topicId(), "topicId");
        var environmentId = environments.resolve(query.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireReadableTopicScope(platformAdmin, scopedTeamIds);
        return topics.getById(environmentId, query, platformAdmin, scopedTeamIds).orElseThrow();
    }
}
