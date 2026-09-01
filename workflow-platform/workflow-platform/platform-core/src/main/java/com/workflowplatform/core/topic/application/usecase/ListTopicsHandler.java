package com.workflowplatform.core.topic.application.usecase;

import com.workflowplatform.core.topic.application.port.in.ListTopicsUseCase;
import com.workflowplatform.core.topic.application.port.out.CurrentTopicActorPort;
import com.workflowplatform.core.topic.application.port.out.TopicEnvironmentPort;
import com.workflowplatform.core.topic.application.port.out.TopicQueryPort;
import com.workflowplatform.core.topic.application.port.out.TopicScopeAuthorizationPort;
import com.workflowplatform.core.topic.application.query.ListTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicPageView;

public final class ListTopicsHandler implements ListTopicsUseCase {
    private final TopicEnvironmentPort environments;
    private final CurrentTopicActorPort currentActor;
    private final TopicScopeAuthorizationPort authorization;
    private final TopicQueryPort topics;

    public ListTopicsHandler(TopicEnvironmentPort environments, CurrentTopicActorPort currentActor, TopicScopeAuthorizationPort authorization, TopicQueryPort topics) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.topics = topics;
    }

    @Override
    public TopicPageView execute(ListTopicsQuery query) {
        var environmentId = environments.resolve(query.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireReadableTopicScope(platformAdmin, scopedTeamIds);
        return topics.list(environmentId, query, platformAdmin, scopedTeamIds);
    }
}
