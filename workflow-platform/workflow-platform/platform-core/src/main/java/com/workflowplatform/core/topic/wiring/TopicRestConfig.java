package com.workflowplatform.core.topic.wiring;

import com.workflowplatform.core.topic.interfaces.rest.mapper.TopicRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TopicRestConfig {
    @Bean TopicRestMapper topicRestMapper() { return new TopicRestMapper(); }
}
