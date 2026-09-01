package com.workflowplatform.core.topic.application.usecase;

import com.workflowplatform.core.topic.application.port.in.LookupTopicsUseCase;
import com.workflowplatform.core.topic.application.port.out.CurrentTopicActorPort;
import com.workflowplatform.core.topic.application.port.out.TopicEnvironmentPort;
import com.workflowplatform.core.topic.application.port.out.TopicQueryPort;
import com.workflowplatform.core.topic.application.port.out.TopicScopeAuthorizationPort;
import com.workflowplatform.core.topic.application.query.LookupTopicsQuery;
import com.workflowplatform.core.topic.application.view.TopicLookupView;
import java.util.List;

public final class LookupTopicsHandler implements LookupTopicsUseCase {
    private final TopicEnvironmentPort environments;
    private final CurrentTopicActorPort currentActor;
    private final TopicScopeAuthorizationPort authorization;
    private final TopicQueryPort topics;

    public LookupTopicsHandler(TopicEnvironmentPort environments, CurrentTopicActorPort currentActor, TopicScopeAuthorizationPort authorization, TopicQueryPort topics) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.topics = topics;
    }

    @Override
    public List<TopicLookupView> execute(LookupTopicsQuery query) {
        var environmentId = environments.resolve(query.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireReadableTopicScope(platformAdmin, scopedTeamIds);
        return topics.lookup(environmentId, query, platformAdmin, scopedTeamIds);
    }
}
