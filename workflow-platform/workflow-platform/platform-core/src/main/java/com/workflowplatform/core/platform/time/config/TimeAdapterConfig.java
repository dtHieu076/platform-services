package com.workflowplatform.core.platform.time.config;

import com.workflowplatform.core.platform.time.SystemClockAdapter;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeAdapterConfig {

  @Bean(name = "platformSystemUtcClock")
  @ConditionalOnMissingBean(name = "platformSystemUtcClock")
  Clock platformSystemUtcClock() {
    return Clock.systemUTC();
  }

  @Bean
  @ConditionalOnMissingBean(ClockPort.class)
  ClockPort clockPort(Clock platformSystemUtcClock) {
    return new SystemClockAdapter(platformSystemUtcClock);
  }
}
