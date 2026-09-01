package com.workflowplatform.core.topic.application.usecase;

import com.workflowplatform.core.topic.application.command.UpdateTopicConfigCommand;
import com.workflowplatform.core.topic.application.mapper.TopicViewMapper;
import com.workflowplatform.core.topic.application.port.in.UpdateTopicConfigUseCase;
import com.workflowplatform.core.topic.application.port.out.CurrentTopicActorPort;
import com.workflowplatform.core.topic.application.port.out.TopicAuditPort;
import com.workflowplatform.core.topic.application.port.out.TopicEnvironmentPort;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.application.port.out.TopicScopeAuthorizationPort;
import com.workflowplatform.core.topic.application.view.TopicDetailView;
import com.workflowplatform.core.topic.domain.model.TopicConfig;
import com.workflowplatform.core.topic.domain.policy.TopicConfigPolicy;
import com.workflowplatform.core.topic.domain.valueobject.MaxRetryCount;
import com.workflowplatform.core.topic.domain.valueobject.RetryBackoffMillis;
import com.workflowplatform.core.topic.domain.valueobject.RetryTimeoutMillis;
import java.time.Clock;

public final class UpdateTopicConfigHandler implements UpdateTopicConfigUseCase {
    private final TopicEnvironmentPort environments;
    private final CurrentTopicActorPort currentActor;
    private final TopicScopeAuthorizationPort authorization;
    private final TopicRepositoryPort repository;
    private final TopicAuditPort audit;
    private final TopicConfigPolicy policy;
    private final TopicViewMapper mapper;
    private final Clock clock;

    public UpdateTopicConfigHandler(TopicEnvironmentPort environments, CurrentTopicActorPort currentActor, TopicScopeAuthorizationPort authorization,
        TopicRepositoryPort repository, TopicAuditPort audit, TopicConfigPolicy policy, TopicViewMapper mapper, Clock clock) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.repository = repository;
        this.audit = audit;
        this.policy = policy;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public TopicDetailView execute(UpdateTopicConfigCommand command) {
        var environmentId = environments.resolve(command.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireWritableTopicScope(platformAdmin, scopedTeamIds);
        var before = repository.findById(environmentId, command.topicId()).orElseThrow();
        var oldConfig = before.config();
        var maxRetry = MaxRetryCount.of(command.maxRetryCount());
        var backoff = RetryBackoffMillis.of(command.retryBackoffMillis());
        var timeout = RetryTimeoutMillis.of(command.retryTimeoutMillis());
        policy.validate(maxRetry, backoff, timeout);
        TopicConfig nextConfig = oldConfig.withRetryPolicy(maxRetry, backoff, timeout, clock.instant(), currentActor.currentActorId());
        var saved = repository.save(before.withConfig(nextConfig, clock.instant()));
        audit.recordConfigUpdated(environmentId, before, saved, command.reason());
        return mapper.toDetail(saved);
    }
}
