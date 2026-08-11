package com.reportplatform.core.consumer.wiring;

import com.reportplatform.core.consumer.application.port.in.DeactivateConsumerUseCase;
import com.reportplatform.core.consumer.application.port.out.ApiKeyAuthCachePort;
import com.reportplatform.core.consumer.application.port.out.ApiKeyGenerator;
import com.reportplatform.core.consumer.application.port.out.ApiKeyHasher;
import com.reportplatform.core.consumer.application.port.out.ConsumerEventPublisher;
import com.reportplatform.core.consumer.application.port.out.ConsumerReadModel;
import com.reportplatform.core.consumer.application.port.out.ConsumerRepository;
import com.reportplatform.core.consumer.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.consumer.application.port.out.WebhookSecretGenerator;
import com.reportplatform.core.consumer.infrastructure.cache.RedisApiKeyAuthCacheAdapter;
import com.reportplatform.core.consumer.infrastructure.dependency.ConsumerTenantDependencyContributor;
import com.reportplatform.core.consumer.infrastructure.messaging.ConsumerAuthCacheEvictionListener;
import com.reportplatform.core.consumer.infrastructure.messaging.ConsumerEventPublisherAdapter;
import com.reportplatform.core.consumer.infrastructure.persistence.repository.ConsumerRepositoryAdapter;
import com.reportplatform.core.consumer.infrastructure.persistence.repository.ConsumerSpringDataRepository;
import com.reportplatform.core.consumer.infrastructure.readmodel.ConsumerReadModelAdapter;
import com.reportplatform.core.consumer.infrastructure.security.ApiKeyGeneratorAdapter;
import com.reportplatform.core.consumer.infrastructure.security.HashServiceApiKeyHasherAdapter;
import com.reportplatform.core.consumer.infrastructure.security.SecureRandomWebhookSecretGeneratorAdapter;
import com.reportplatform.core.consumer.infrastructure.tenantlookup.GetTenantStatusLookupAdapter;
import com.reportplatform.core.platform.cache.redis.RedisJsonCache;
import com.reportplatform.core.platform.security.crypto.HashService;
import com.reportplatform.core.tenant.application.port.in.GetTenantUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;

@Configuration
class ConsumerAdapterConfig {

    @Bean
    ConsumerRepository consumerRepository(ConsumerSpringDataRepository sd) {
        return new ConsumerRepositoryAdapter(sd);
    }

    @Bean
    ConsumerReadModel consumerReadModel(JdbcTemplate jdbc) {
        return new ConsumerReadModelAdapter(jdbc);
    }

    @Bean
    ConsumerEventPublisher consumerEventPublisher(ApplicationEventPublisher pub) {
        return new ConsumerEventPublisherAdapter(pub);
    }

    @Bean
    ApiKeyGenerator consumerApiKeyGenerator(
            com.reportplatform.core.platform.security.crypto.ApiKeyGenerator platformGen) {
        return new ApiKeyGeneratorAdapter(platformGen);
    }

    @Bean
    ApiKeyHasher consumerApiKeyHasher(HashService hashService) {
        return new HashServiceApiKeyHasherAdapter(hashService);
    }

    @Bean
    WebhookSecretGenerator consumerWebhookSecretGenerator(HashService hashService) {
        return new SecureRandomWebhookSecretGeneratorAdapter(hashService);
    }

    // US-05 — GIỮ NGUYÊN.
    @Bean
    TenantDependencyContributor consumerTenantDependencyContributor(
            ConsumerSpringDataRepository sd,
            DeactivateConsumerUseCase deactivateConsumerUseCase) {
        return new ConsumerTenantDependencyContributor(sd, deactivateConsumerUseCase);
    }

    // US-03 GĐ1 — GIỮ NGUYÊN.
    @Bean
    TenantStatusLookupPort consumerTenantStatusLookupPort(GetTenantUseCase getTenantUseCase) {
        return new GetTenantStatusLookupAdapter(getTenantUseCase);
    }

    // US-03 GĐ2 — cache + eviction listener.
    @Bean
    ApiKeyAuthCachePort consumerApiKeyAuthCache(
            RedisJsonCache redisJsonCache,
            @Value("${security.apikey-cache.ttl-seconds:300}") long ttlSeconds) {
        return new RedisApiKeyAuthCacheAdapter(redisJsonCache, Duration.ofSeconds(ttlSeconds));
    }

    @Bean
    ConsumerAuthCacheEvictionListener consumerAuthCacheEvictionListener(ApiKeyAuthCachePort cache) {
        return new ConsumerAuthCacheEvictionListener(cache);
    }
}
