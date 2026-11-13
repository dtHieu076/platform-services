package com.workflowplatform.core.selfhealing.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@Configuration
@EnableConfigurationProperties(SelfHealingProperties.class)
public class SelfHealingConfig {

  @Bean("agentTaskScheduler")
  TaskScheduler agentTaskScheduler(SelfHealingProperties props) {
    var s = new ThreadPoolTaskScheduler();
    int size =
        props.agent() != null && props.agent().runnerPoolSize() != null
            ? props.agent().runnerPoolSize()
            : 4;
    s.setPoolSize(size);
    s.setThreadNamePrefix("agent-sched-");
    s.initialize();
    return s;
  }
}
