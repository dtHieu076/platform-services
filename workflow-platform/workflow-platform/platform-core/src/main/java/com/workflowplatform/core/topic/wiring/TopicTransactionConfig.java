package com.workflowplatform.core.topic.wiring;

import com.workflowplatform.core.topic.application.mapper.TopicViewMapper;
import com.workflowplatform.core.topic.application.port.in.GetTopicByIdUseCase;
import com.workflowplatform.core.topic.application.port.in.ListTopicsUseCase;
import com.workflowplatform.core.topic.application.port.in.LookupTopicsUseCase;
import com.workflowplatform.core.topic.application.port.in.UpdateTopicConfigUseCase;
import com.workflowplatform.core.topic.application.port.out.CurrentTopicActorPort;
import com.workflowplatform.core.topic.application.port.out.TopicAuditPort;
import com.workflowplatform.core.topic.application.port.out.TopicEnvironmentPort;
import com.workflowplatform.core.topic.application.port.out.TopicQueryPort;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.application.port.out.TopicScopeAuthorizationPort;
import com.workflowplatform.core.topic.application.usecase.GetTopicByIdHandler;
import com.workflowplatform.core.topic.application.usecase.ListTopicsHandler;
import com.workflowplatform.core.topic.application.usecase.LookupTopicsHandler;
import com.workflowplatform.core.topic.application.usecase.UpdateTopicConfigHandler;
import com.workflowplatform.core.topic.domain.policy.TopicConfigPolicy;
import com.workflowplatform.core.topic.infrastructure.transaction.TransactionalGetTopicByIdUseCase;
import com.workflowplatform.core.topic.infrastructure.transaction.TransactionalListTopicsUseCase;
import com.workflowplatform.core.topic.infrastructure.transaction.TransactionalLookupTopicsUseCase;
import com.workflowplatform.core.topic.infrastructure.transaction.TransactionalUpdateTopicConfigUseCase;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TopicTransactionConfig {
    @Bean ListTopicsUseCase listTopicsUseCase(TopicEnvironmentPort environments, CurrentTopicActorPort currentActor, TopicScopeAuthorizationPort authorization, TopicQueryPort topics) { return new TransactionalListTopicsUseCase(new ListTopicsHandler(environments, currentActor, authorization, topics)); }
    @Bean GetTopicByIdUseCase getTopicByIdUseCase(TopicEnvironmentPort environments, CurrentTopicActorPort currentActor, TopicScopeAuthorizationPort authorization, TopicQueryPort topics) { return new TransactionalGetTopicByIdUseCase(new GetTopicByIdHandler(environments, currentActor, authorization, topics)); }
    @Bean LookupTopicsUseCase lookupTopicsUseCase(TopicEnvironmentPort environments, CurrentTopicActorPort currentActor, TopicScopeAuthorizationPort authorization, TopicQueryPort topics) { return new TransactionalLookupTopicsUseCase(new LookupTopicsHandler(environments, currentActor, authorization, topics)); }
    @Bean UpdateTopicConfigUseCase updateTopicConfigUseCase(TopicEnvironmentPort environments, CurrentTopicActorPort currentActor, TopicScopeAuthorizationPort authorization, TopicRepositoryPort repository, TopicAuditPort audit, TopicConfigPolicy policy, TopicViewMapper mapper, Clock topicClock) { return new TransactionalUpdateTopicConfigUseCase(new UpdateTopicConfigHandler(environments, currentActor, authorization, repository, audit, policy, mapper, topicClock)); }
}
