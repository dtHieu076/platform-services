package com.workflowplatform.core.worker.wiring;

import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.domain.valueobject.WorkerLeaseTtl;
import com.workflowplatform.core.worker.infrastructure.registry.InMemoryWorkerRegistryAdapter;
import com.workflowplatform.core.worker.infrastructure.registry.RedisWorkerRegistryAdapter;
import com.workflowplatform.core.worker.infrastructure.registry.WorkerRegistryEntryMapper;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import com.workflowplatform.core.integration.application.port.out.ServiceWorkerCountPort;
import com.workflowplatform.core.worker.infrastructure.integration.IntegrationServiceWorkerCountAdapter;

@Configuration
public class WorkerRegistryConfig {
    @Bean
    WorkerRegistryEntryMapper workerRegistryEntryMapper() {
        return new WorkerRegistryEntryMapper();
    }

    @Bean
    WorkerLeaseTtl workerLeaseTtl(@Value("${worker.registry.lease-ttl:60s}") Duration ttl) {
        return WorkerLeaseTtl.of(ttl);
    }

    @Bean
    @ConditionalOnProperty(name = "worker.registry.provider", havingValue = "redis")
    WorkerRegistryPort redisWorkerRegistryPort(RedisTemplate<String, Object> redisTemplate, WorkerRegistryEntryMapper mapper,
                    WorkerLeaseTtl ttl) {
        return new RedisWorkerRegistryAdapter(redisTemplate, mapper, ttl);
    }

    @Bean
    @ConditionalOnProperty(name = "worker.registry.provider", havingValue = "memory", matchIfMissing = true)
    WorkerRegistryPort inMemoryWorkerRegistryPort(WorkerLeaseTtl ttl, Clock clock) {
        return new InMemoryWorkerRegistryAdapter(ttl, clock);
    }

    @Bean
    ServiceWorkerCountPort integrationServiceWorkerCountPort(WorkerRegistryPort registry) {
        return new IntegrationServiceWorkerCountAdapter(registry);
    }
}
