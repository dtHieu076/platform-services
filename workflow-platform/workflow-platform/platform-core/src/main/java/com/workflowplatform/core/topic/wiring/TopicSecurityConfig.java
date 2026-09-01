package com.workflowplatform.core.topic.wiring;

import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.topic.application.port.out.CurrentTopicActorPort;
import com.workflowplatform.core.topic.application.port.out.TopicScopeAuthorizationPort;
import com.workflowplatform.core.topic.domain.policy.TopicReadScopePolicy;
import com.workflowplatform.core.topic.infrastructure.security.CurrentTopicActorAdapter;
import com.workflowplatform.core.topic.infrastructure.security.TopicScopeAuthorizationAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TopicSecurityConfig {

    /**
     * Khởi tạo Adapter truy xuất thông tin Actor hiện tại trong phạm vi Module Topic.
     */
    @Bean
    CurrentTopicActorPort currentTopicActorPort(
            ActorContextPort actorContext
    ) {
        return new CurrentTopicActorAdapter(actorContext);
    }

    /**
     * Khởi tạo Adapter xử lý ủy quyền và kiểm tra phạm vi truy cập (Scope Authorization) của Topic.
     */
    @Bean
    TopicScopeAuthorizationPort topicScopeAuthorizationPort(
            TopicReadScopePolicy policy
    ) {
        return new TopicScopeAuthorizationAdapter(policy);
    }
}