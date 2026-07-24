package com.workflowplatform.core.common.environment;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.infrastructure.redis.cache.CacheService;
import com.workflowplatform.core.systemconfig.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.EnvironmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EnvironmentResolverImpl implements EnvironmentResolver {

    private static final String CACHE_PREFIX = "env-name-to-id:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final EnvironmentRepository environmentRepository;
    private final CacheService cacheService;

    @Override
    public UUID resolve(String environmentName) {
        // Step 1: validate input
        if (environmentName == null || environmentName.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "X-Environment header is required");
        }

        // Step 2: try cache first (Read as String.class instead of UUID.class)
        String cacheKey = CACHE_PREFIX + environmentName;
        String cachedString = cacheService.get(cacheKey, String.class);
        if (cachedString != null) {
            return UUID.fromString(cachedString);
        }

        // Step 3: fall back to database lookup
        EnvironmentEntity entity = environmentRepository.findByName(environmentName)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR,
                        "Unknown environment: " + environmentName));

        // Step 4: populate cache (Convert UUID to String before storing in Redis)
        cacheService.set(cacheKey, entity.getId().toString(), CACHE_TTL);
        return entity.getId();
    }
}