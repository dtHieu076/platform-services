package com.workflowplatform.core.platform.lock.wiring;

import com.workflowplatform.core.platform.lock.memory.InMemoryLockAdapter;
import com.workflowplatform.core.platform.lock.redis.RedisLockAdapter;
import com.workflowplatform.core.shared.application.port.out.LockPort;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

/** Selects exactly one common lock provider. Memory is the default. */
@Configuration
public class LockAdapterConfig {

    @Bean
    @ConditionalOnProperty(name = "platform.lock.provider", havingValue = "memory", matchIfMissing = true)
    LockPort inMemoryLockPort() {
        return new InMemoryLockAdapter();
    }

    @Bean
    @ConditionalOnProperty(name = "platform.lock.provider", havingValue = "redis")
    LockPort redisLockPort(RedisTemplate<String, Object> redisTemplate) {
        return new RedisLockAdapter(redisTemplate);
    }
}
