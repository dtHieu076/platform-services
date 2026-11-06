package com.workflowplatform.core.selfhealing.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Configuration
public class SelfHealingConfig {

    @Bean("agentTaskScheduler")
    @Primary
    TaskScheduler agentTaskScheduler(SelfHealingProperties props) {
        var s = new ThreadPoolTaskScheduler();
        int size = props.agent() != null && props.agent().runnerPoolSize() != null
                ? props.agent().runnerPoolSize()
                : 4;
        s.setPoolSize(size);
        s.setThreadNamePrefix("agent-sched-");
        s.initialize();
        return s;
    }
}