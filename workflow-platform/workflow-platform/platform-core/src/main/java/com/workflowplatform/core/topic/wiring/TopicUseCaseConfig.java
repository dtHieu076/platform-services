package com.workflowplatform.core.topic.wiring;

import com.workflowplatform.core.topic.application.mapper.TopicConfigViewMapper;
import com.workflowplatform.core.topic.application.mapper.TopicViewMapper;
import com.workflowplatform.core.topic.domain.policy.TopicConfigPolicy;
import com.workflowplatform.core.topic.domain.policy.TopicReadScopePolicy;
import com.workflowplatform.core.topic.domain.policy.TopicUniquenessPolicy;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TopicUseCaseConfig {
    @Bean TopicConfigViewMapper topicConfigViewMapper() { return new TopicConfigViewMapper(); }
    @Bean TopicViewMapper topicViewMapper(TopicConfigViewMapper configViewMapper) { return new TopicViewMapper(configViewMapper); }
    @Bean TopicConfigPolicy topicConfigPolicy() { return new TopicConfigPolicy(); }
    @Bean TopicReadScopePolicy topicReadScopePolicy() { return new TopicReadScopePolicy(); }
    @Bean TopicUniquenessPolicy topicUniquenessPolicy() { return new TopicUniquenessPolicy(); }
    @Bean Clock topicClock() { return Clock.systemUTC(); }
}
