package com.workflowplatform.core.platform.ratelimit.wiring;

import com.workflowplatform.core.platform.ratelimit.memory.InMemoryRateLimitAdapter;
import com.workflowplatform.core.platform.ratelimit.redis.RedisRateLimitAdapter;
import com.workflowplatform.core.shared.application.port.out.RateLimitPort;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

/** Selects exactly one shared rate-limit provider. Memory is the default. */
@Configuration
public class RateLimitAdapterConfig {

    @Bean
    @ConditionalOnProperty(name = "platform.ratelimit.provider", havingValue = "memory", matchIfMissing = true)
    RateLimitPort inMemoryRateLimitPort() {
        return new InMemoryRateLimitAdapter();
    }

    @Bean
    @ConditionalOnProperty(name = "platform.ratelimit.provider", havingValue = "redis")
    RateLimitPort redisRateLimitPort(RedisTemplate<String, Object> redisTemplate) {
        return new RedisRateLimitAdapter(redisTemplate);
    }
}
