package com.reportplatform.core.provider.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "provider_registration",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_provider_api_key_prefix", columnNames = "api_key_prefix"),
                @UniqueConstraint(name = "uk_provider_tenant_code", columnNames = {"tenant_id", "provider_code"})
        },
        indexes = {
                @Index(name = "idx_provider_tenant", columnList = "tenant_id"),
                @Index(name = "idx_provider_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ProviderJpaEntity extends BaseJpaEntity {

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "provider_code", nullable = false, length = 64)
    private String providerCode;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "api_key_hash", nullable = false, length = 255)
    private String apiKeyHash;

    @Column(name = "api_key_prefix", nullable = false, length = 12)
    private String apiKeyPrefix;

    @Column(name = "retry_strategy", nullable = false, length = 16)
    private String retryStrategy;

    @Column(name = "retry_max_attempts", nullable = false)
    private Integer retryMaxAttempts;

    @Column(name = "retry_initial_delay_ms", nullable = false)
    private Long retryInitialDelayMs;

    @Column(name = "retry_max_delay_ms", nullable = false)
    private Long retryMaxDelayMs;

    @Column(name = "callback_url", length = 500)
    private String callbackUrl;

    @Column(name = "status", nullable = false, length = 16)
    private String status;
}
