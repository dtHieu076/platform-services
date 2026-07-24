package com.workflowplatform.core.infrastructure.redis.workerregistry;

import com.workflowplatform.core.jobgateway.WorkerRegistryEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/** Default implementation of {@link WorkerRegistryService}, TTL fixed at 60 seconds per DB spec section 3.4 note. */
@Service
@RequiredArgsConstructor
public class WorkerRegistryServiceImpl implements WorkerRegistryService {

    private static final String KEY_PREFIX = "worker-registry:";
    private static final Duration TTL = Duration.ofSeconds(60);

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public void register(WorkerRegistryEntry entry) {
        // Step 1: store the entry as JSON under the worker-scoped key with a fixed TTL
        redisTemplate.opsForValue().set(KEY_PREFIX + entry.getWorkerId(), entry, TTL);
    }

    @Override
    public Optional<WorkerRegistryEntry> get(String workerId) {
        // Step 1: read the current entry, if the TTL has not expired
        Object raw = redisTemplate.opsForValue().get(KEY_PREFIX + workerId);
        if (raw instanceof WorkerRegistryEntry entry) {
            return Optional.of(entry);
        }
        return Optional.empty();
    }

    @Override
    public boolean refreshTtl(String workerId) {
        // Step 1: extend the TTL only if the key still exists
        Boolean result = redisTemplate.expire(KEY_PREFIX + workerId, TTL);
        return Boolean.TRUE.equals(result);
    }
}
