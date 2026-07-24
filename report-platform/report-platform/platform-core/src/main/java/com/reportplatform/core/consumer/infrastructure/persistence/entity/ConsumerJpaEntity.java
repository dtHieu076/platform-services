package com.reportplatform.core.consumer.infrastructure.persistence.entity;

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
        name = "consumer_registration",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_consumer_api_key_prefix", columnNames = "api_key_prefix"),
                @UniqueConstraint(name = "uk_consumer_tenant_code", columnNames = {"tenant_id", "consumer_code"})
        },
        indexes = {
                @Index(name = "idx_consumer_tenant", columnList = "tenant_id"),
                @Index(name = "idx_consumer_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ConsumerJpaEntity extends BaseJpaEntity {

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "consumer_code", nullable = false, length = 64)
    private String consumerCode;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "api_key_hash", nullable = false, length = 255)
    private String apiKeyHash;

    @Column(name = "api_key_prefix", nullable = false, length = 12)
    private String apiKeyPrefix;

    @Column(name = "webhook_url", length = 500)
    private String webhookUrl;

    @Column(name = "webhook_secret_hash", length = 255)
    private String webhookSecretHash;

    @Column(name = "status", nullable = false, length = 16)
    private String status;
}
