package com.reportplatform.core.provider.wiring;

import com.reportplatform.core.platform.cache.redis.RedisJsonCache;
import com.reportplatform.core.platform.security.crypto.HashService;
import com.reportplatform.core.provider.application.port.in.DeactivateProviderUseCase;
import com.reportplatform.core.provider.application.port.out.ApiKeyAuthCachePort;
import com.reportplatform.core.provider.application.port.out.ApiKeyGenerator;
import com.reportplatform.core.provider.application.port.out.ApiKeyHasher;
import com.reportplatform.core.provider.application.port.out.CallbackProbePort;
import com.reportplatform.core.provider.application.port.out.ProviderEventPublisher;
import com.reportplatform.core.provider.application.port.out.ProviderReadModel;
import com.reportplatform.core.provider.application.port.out.ProviderRepository;
import com.reportplatform.core.provider.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.provider.infrastructure.callback.HttpCallbackProbeAdapter;
import com.reportplatform.core.provider.infrastructure.cache.RedisApiKeyAuthCacheAdapter;
import com.reportplatform.core.provider.infrastructure.dependency.ProviderTenantDependencyContributor;
import com.reportplatform.core.provider.infrastructure.messaging.ProviderAuthCacheEvictionListener;
import com.reportplatform.core.provider.infrastructure.messaging.ProviderEventPublisherAdapter;
import com.reportplatform.core.provider.infrastructure.persistence.repository.ProviderRepositoryAdapter;
import com.reportplatform.core.provider.infrastructure.persistence.repository.ProviderSpringDataRepository;
import com.reportplatform.core.provider.infrastructure.readmodel.ProviderReadModelAdapter;
import com.reportplatform.core.provider.infrastructure.security.ApiKeyGeneratorAdapter;
import com.reportplatform.core.provider.infrastructure.security.HashServiceApiKeyHasherAdapter;
import com.reportplatform.core.provider.infrastructure.tenantlookup.GetTenantStatusLookupAdapter;
import com.reportplatform.core.tenant.application.port.in.GetTenantUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantDependencyContributor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
class ProviderAdapterConfig {

    @Bean
    ProviderRepository providerRepository(ProviderSpringDataRepository sd) {
        return new ProviderRepositoryAdapter(sd);
    }

    @Bean
    ProviderReadModel providerReadModel(JdbcTemplate jdbc) {
        return new ProviderReadModelAdapter(jdbc);
    }

    @Bean
    ProviderEventPublisher providerEventPublisher(ApplicationEventPublisher springPub) {
        return new ProviderEventPublisherAdapter(springPub);
    }

    @Bean
    ApiKeyGenerator providerApiKeyGenerator(
            com.reportplatform.core.platform.security.crypto.ApiKeyGenerator platformGen) {
        return new ApiKeyGeneratorAdapter(platformGen);
    }

    @Bean
    ApiKeyHasher providerApiKeyHasher(HashService hashService) {
        return new HashServiceApiKeyHasherAdapter(hashService);
    }

    // US-05 — GIỮ NGUYÊN.
    @Bean
    TenantDependencyContributor providerTenantDependencyContributor(
            ProviderSpringDataRepository sd,
            DeactivateProviderUseCase deactivateProviderUseCase) {
        return new ProviderTenantDependencyContributor(sd, deactivateProviderUseCase);
    }

    // US-03 GĐ1 — GIỮ NGUYÊN.
    @Bean
    TenantStatusLookupPort providerTenantStatusLookupPort(GetTenantUseCase getTenantUseCase) {
        return new GetTenantStatusLookupAdapter(getTenantUseCase);
    }

    // US-03 GĐ2 — GIỮ NGUYÊN.
    @Bean
    ApiKeyAuthCachePort providerApiKeyAuthCache(
            RedisJsonCache redisJsonCache,
            @Value("${security.apikey-cache.ttl-seconds:300}") long ttlSeconds) {
        return new RedisApiKeyAuthCacheAdapter(redisJsonCache, Duration.ofSeconds(ttlSeconds));
    }

    @Bean
    ProviderAuthCacheEvictionListener providerAuthCacheEvictionListener(ApiKeyAuthCachePort cache) {
        return new ProviderAuthCacheEvictionListener(cache);
    }

    // US-12 — probe callback bằng HttpClient (dùng bean platformHttpClient của platform).
    @Bean
    CallbackProbePort providerCallbackProbePort(
            HttpClient platformHttpClient,
            @Value("${provider.callback-test.timeout-seconds:5}") long timeoutSeconds) {
        return new HttpCallbackProbeAdapter(platformHttpClient, Duration.ofSeconds(timeoutSeconds));
    }
}
