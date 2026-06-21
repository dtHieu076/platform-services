package com.reportplatform.core.provider;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "provider_registration")
public class ProviderRegistrationEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "callback_url", length = 512, nullable = false)
    private String callbackUrl;

    @Column(name = "api_key_hash", length = 255, nullable = false)
    private String apiKeyHash;

    @Column(name = "api_key_prefix", length = 12, nullable = false)
    private String apiKeyPrefix;

    @Column(name = "max_attempts")
    private Integer maxAttempts;

    @Column(name = "initial_backoff_ms")
    private Integer initialBackoffMs;

    @Column(name = "backoff_multiplier", precision = 3, scale = 1)
    private BigDecimal backoffMultiplier;

    @Column(name = "timeout_ms")
    private Integer timeoutMs;

    @Column(name = "pull_rate_limit_per_min", nullable = false)
    private Integer pullRateLimitPerMin;

    @Column(name = "max_payload_bytes", nullable = false)
    private Long maxPayloadBytes;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ProviderStatus status;

    public enum ProviderStatus {
        ACTIVE, REVOKED
    }
}
