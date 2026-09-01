package com.workflowplatform.core.topic.wiring;

import com.workflowplatform.core.topic.application.mapper.TopicViewMapper;
import com.workflowplatform.core.topic.application.port.out.TopicQueryPort;
import com.workflowplatform.core.topic.application.port.out.TopicRepositoryPort;
import com.workflowplatform.core.topic.infrastructure.persistence.adapter.JpaTopicQueryAdapter;
import com.workflowplatform.core.topic.infrastructure.persistence.adapter.JpaTopicRepositoryAdapter;
import com.workflowplatform.core.topic.infrastructure.persistence.mapper.TopicConfigJpaMapper;
import com.workflowplatform.core.topic.infrastructure.persistence.mapper.TopicJpaMapper;
import com.workflowplatform.core.topic.infrastructure.persistence.repository.TopicConfigSpringDataRepository;
import com.workflowplatform.core.topic.infrastructure.persistence.repository.TopicSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TopicPersistenceConfig {
    @Bean TopicJpaMapper topicJpaMapper() { return new TopicJpaMapper(); }
    @Bean TopicConfigJpaMapper topicConfigJpaMapper() { return new TopicConfigJpaMapper(); }
    @Bean TopicRepositoryPort topicRepositoryPort(TopicSpringDataRepository topics, TopicConfigSpringDataRepository configs, TopicJpaMapper topicMapper, TopicConfigJpaMapper configMapper) { return new JpaTopicRepositoryAdapter(topics, configs, topicMapper, configMapper); }
    @Bean TopicQueryPort topicQueryPort(TopicSpringDataRepository topics, TopicConfigSpringDataRepository configs, TopicJpaMapper topicMapper, TopicConfigJpaMapper configMapper, TopicViewMapper viewMapper) { return new JpaTopicQueryAdapter(topics, configs, topicMapper, configMapper, viewMapper); }
}
