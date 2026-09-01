package com.workflowplatform.core.platform.cache.wiring;

import com.workflowplatform.core.platform.cache.memory.InMemoryCacheAdapter;
import com.workflowplatform.core.platform.cache.redis.RedisCacheAdapter;
import com.workflowplatform.core.shared.application.port.out.CachePort;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

/** Selects exactly one common cache provider. Memory is the default provider. */
@Configuration
public class CacheAdapterConfig {

    @Bean
    @ConditionalOnProperty(
            name = "platform.cache.provider",
            havingValue = "memory",
            matchIfMissing = true
    )
    CachePort inMemoryCachePort() {
        return new InMemoryCacheAdapter(Clock.systemUTC());
    }

    @Bean
    @ConditionalOnProperty(
            name = "platform.cache.provider",
            havingValue = "redis"
    )
    CachePort redisCachePort(RedisTemplate<String, Object> redisTemplate) {
        return new RedisCacheAdapter(redisTemplate);
    }
}