package com.yourplatform.core.common.environment;

import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.infrastructure.redis.CacheService;
import com.yourplatform.core.systemconfig.EnvironmentEntity;
import com.yourplatform.core.systemconfig.EnvironmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

/**
 * Default implementation of {@link EnvironmentResolver}. Environment rows
 * change extremely rarely, so lookups are cached in Redis via
 * {@link CacheService} to avoid a DB round-trip on every single request.
 */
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

        // Step 2: try cache first
        String cacheKey = CACHE_PREFIX + environmentName;
        UUID cached = cacheService.get(cacheKey, UUID.class);
        if (cached != null) {
            return cached;
        }

        // Step 3: fall back to database lookup
        EnvironmentEntity entity = environmentRepository.findByName(environmentName)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR,
                        "Unknown environment: " + environmentName));

        // Step 4: populate cache for subsequent lookups
        cacheService.set(cacheKey, entity.getId(), CACHE_TTL);
        return entity.getId();
    }
}
