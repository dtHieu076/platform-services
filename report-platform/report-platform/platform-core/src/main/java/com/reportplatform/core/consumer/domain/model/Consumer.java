package com.reportplatform.core.consumer.domain.model;

import com.reportplatform.core.consumer.domain.event.ConsumerApiKeyRotatedEvent;
import com.reportplatform.core.consumer.domain.event.ConsumerDeactivatedEvent;
import com.reportplatform.core.consumer.domain.event.ConsumerProfileUpdatedEvent;
import com.reportplatform.core.consumer.domain.event.ConsumerRegisteredEvent;
import com.reportplatform.core.consumer.domain.event.ConsumerWebhookSecretRotatedEvent;
import com.reportplatform.core.consumer.domain.exception.ConsumerAlreadyInactiveException;
import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Objects;
import java.util.Optional;

/**
 * Aggregate Root — Consumer.
 *
 * <p>Invariant:
 * <ul>
 *   <li>Aggregate KHÔNG giữ raw apiKey / raw webhookSecret — chỉ hash.</li>
 *   <li>Consumer INACTIVE không thể authenticate.</li>
 *   <li>webhookUrl và webhookSecretHash phải cùng có hoặc cùng không (invariant).</li>
 * </ul>
 */
public final class Consumer extends AggregateRoot {

    private final ConsumerId id;
    private final TenantId tenantId;
    private final ConsumerCode consumerCode;
    private String name;
    private String description;
    private ApiKeyHash apiKeyHash;
    private ApiKeyPrefix apiKeyPrefix;
    private WebhookUrl webhookUrl;                 // nullable
    private WebhookSecretHash webhookSecretHash;   // nullable, phải đi cùng webhookUrl
    private ConsumerStatus status;

    private Consumer(ConsumerId id, TenantId tenantId, ConsumerCode code, String name, String description,
                     ApiKeyHash apiKeyHash, ApiKeyPrefix apiKeyPrefix,
                     WebhookUrl webhookUrl, WebhookSecretHash webhookSecretHash,
                     ConsumerStatus status) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.consumerCode = Objects.requireNonNull(code, "consumerCode");
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.apiKeyHash = Objects.requireNonNull(apiKeyHash, "apiKeyHash");
        this.apiKeyPrefix = Objects.requireNonNull(apiKeyPrefix, "apiKeyPrefix");
        assertWebhookInvariant(webhookUrl, webhookSecretHash);
        this.webhookUrl = webhookUrl;
        this.webhookSecretHash = webhookSecretHash;
        this.status = Objects.requireNonNull(status, "status");
    }

    /** Đăng ký consumer mới. Emit {@link ConsumerRegisteredEvent}. */
    public static Consumer register(TenantId tenantId, ConsumerCode code, String name, String description,
                                    ApiKeyHash apiKeyHash, ApiKeyPrefix apiKeyPrefix,
                                    WebhookUrl webhookUrl, WebhookSecretHash webhookSecretHash) {
        Consumer c = new Consumer(ConsumerId.newId(), tenantId, code, name, description,
                apiKeyHash, apiKeyPrefix, webhookUrl, webhookSecretHash, ConsumerStatus.ACTIVE);
        c.registerEvent(ConsumerRegisteredEvent.of(c.id, tenantId, code));
        return c;
    }

    public static Consumer reconstitute(ConsumerId id, TenantId tenantId, ConsumerCode code,
                                        String name, String description,
                                        ApiKeyHash apiKeyHash, ApiKeyPrefix apiKeyPrefix,
                                        WebhookUrl webhookUrl, WebhookSecretHash webhookSecretHash,
                                        ConsumerStatus status) {
        return new Consumer(id, tenantId, code, name, description, apiKeyHash, apiKeyPrefix,
                webhookUrl, webhookSecretHash, status);
    }

    // ---- Behavior ----------------------------------------------------------

    public void rotateApiKey(ApiKeyHash newHash, ApiKeyPrefix newPrefix) {
        this.apiKeyHash = Objects.requireNonNull(newHash, "newHash");
        this.apiKeyPrefix = Objects.requireNonNull(newPrefix, "newPrefix");
        registerEvent(ConsumerApiKeyRotatedEvent.of(this.id, this.tenantId));
    }

    public void rotateWebhookSecret(WebhookSecretHash newHash) {
        if (this.webhookUrl == null) {
            throw new IllegalStateException("Cannot rotate webhook secret when webhookUrl is not set");
        }
        this.webhookSecretHash = Objects.requireNonNull(newHash, "newHash");
        registerEvent(ConsumerWebhookSecretRotatedEvent.of(this.id, this.tenantId));
    }

    /**
     * Update profile. Nếu {@code newWebhookUrl} != null → phải kèm secret hash.
     * Nếu {@code newWebhookUrl} == null → clear cả 2 (secret hash bị bỏ qua).
     * US-08 S1: emit {@link ConsumerProfileUpdatedEvent}.
     */
    public void updateProfile(String newName, String newDescription,
                              WebhookUrl newWebhookUrl, WebhookSecretHash newWebhookSecretHash) {
        this.name = requireNonBlank(newName, "name");
        this.description = newDescription;
        if (newWebhookUrl == null) {
            this.webhookUrl = null;
            this.webhookSecretHash = null;
        } else {
            assertWebhookInvariant(newWebhookUrl, newWebhookSecretHash);
            this.webhookUrl = newWebhookUrl;
            this.webhookSecretHash = newWebhookSecretHash;
        }
        registerEvent(ConsumerProfileUpdatedEvent.of(this.id, this.tenantId));
    }

    public void deactivate() {
        if (this.status == ConsumerStatus.INACTIVE) {
            throw new ConsumerAlreadyInactiveException(this.id);
        }
        this.status = ConsumerStatus.INACTIVE;
        registerEvent(ConsumerDeactivatedEvent.of(this.id, this.tenantId));
    }

    public void reactivate() {
        this.status = ConsumerStatus.ACTIVE;
    }

    // ---- Getters -----------------------------------------------------------

    public ConsumerId id() { return id; }
    public TenantId tenantId() { return tenantId; }
    public ConsumerCode consumerCode() { return consumerCode; }
    public String name() { return name; }
    public String description() { return description; }
    public ApiKeyHash apiKeyHash() { return apiKeyHash; }
    public ApiKeyPrefix apiKeyPrefix() { return apiKeyPrefix; }
    public Optional<WebhookUrl> webhookUrl() { return Optional.ofNullable(webhookUrl); }
    public Optional<WebhookSecretHash> webhookSecretHash() { return Optional.ofNullable(webhookSecretHash); }
    public ConsumerStatus status() { return status; }

    // ---- Helpers -----------------------------------------------------------

    private static void assertWebhookInvariant(WebhookUrl url, WebhookSecretHash secret) {
        if (url != null && secret == null) {
            throw new IllegalArgumentException("webhookSecretHash required when webhookUrl is set");
        }
        if (url == null && secret != null) {
            throw new IllegalArgumentException("webhookSecretHash must be null when webhookUrl is null");
        }
    }

    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return v.trim();
    }
}
