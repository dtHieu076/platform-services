package com.reportplatform.core.provider.domain.model;

import com.reportplatform.core.provider.domain.event.ProviderApiKeyRotatedEvent;
import com.reportplatform.core.provider.domain.event.ProviderDeactivatedEvent;
import com.reportplatform.core.provider.domain.event.ProviderProfileUpdatedEvent;
import com.reportplatform.core.provider.domain.event.ProviderRegisteredEvent;
import com.reportplatform.core.provider.domain.exception.ProviderAlreadyInactiveException;
import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Objects;
import java.util.Optional;

/**
 * Aggregate Root — Provider (đơn vị cung cấp data cho platform).
 *
 * <p>Invariant:
 * <ul>
 *   <li>Aggregate KHÔNG giữ raw apiKey — chỉ hash + prefix.</li>
 *   <li>Provider INACTIVE không thể authenticate.</li>
 *   <li>Rotate apiKey → replace hash + prefix, không cần transition status.</li>
 * </ul>
 * US-11: updateProfile phát {@link ProviderProfileUpdatedEvent}.
 */
public final class Provider extends AggregateRoot {

    private final ProviderId id;
    private final TenantId tenantId;
    private final ProviderCode providerCode;
    private String name;
    private String description;
    private ApiKeyHash apiKeyHash;
    private ApiKeyPrefix apiKeyPrefix;
    private RetryPolicy retryPolicy;
    private CallbackUrl callbackUrl;   // nullable
    private ProviderStatus status;

    private Provider(ProviderId id, TenantId tenantId, ProviderCode code, String name,
                     String description, ApiKeyHash hash, ApiKeyPrefix prefix,
                     RetryPolicy policy, CallbackUrl callbackUrl, ProviderStatus status) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.providerCode = Objects.requireNonNull(code, "providerCode");
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.apiKeyHash = Objects.requireNonNull(hash, "apiKeyHash");
        this.apiKeyPrefix = Objects.requireNonNull(prefix, "apiKeyPrefix");
        this.retryPolicy = Objects.requireNonNull(policy, "retryPolicy");
        this.callbackUrl = callbackUrl;
        this.status = Objects.requireNonNull(status, "status");
    }

    /** Đăng ký provider mới. Emit {@link ProviderRegisteredEvent}. */
    public static Provider register(TenantId tenantId, ProviderCode code, String name, String description,
                                    ApiKeyHash hash, ApiKeyPrefix prefix, RetryPolicy policy,
                                    CallbackUrl callbackUrl) {
        Provider p = new Provider(ProviderId.newId(), tenantId, code, name, description,
                hash, prefix, policy, callbackUrl, ProviderStatus.ACTIVE);
        p.registerEvent(ProviderRegisteredEvent.of(p.id, tenantId, code));
        return p;
    }

    public static Provider reconstitute(ProviderId id, TenantId tenantId, ProviderCode code,
                                        String name, String description, ApiKeyHash hash,
                                        ApiKeyPrefix prefix, RetryPolicy policy,
                                        CallbackUrl callbackUrl, ProviderStatus status) {
        return new Provider(id, tenantId, code, name, description, hash, prefix, policy, callbackUrl, status);
    }

    // ---- Behavior ----------------------------------------------------------

    public void rotateApiKey(ApiKeyHash newHash, ApiKeyPrefix newPrefix) {
        this.apiKeyHash = Objects.requireNonNull(newHash, "newHash");
        this.apiKeyPrefix = Objects.requireNonNull(newPrefix, "newPrefix");
        registerEvent(ProviderApiKeyRotatedEvent.of(this.id, this.tenantId));
    }

    /** US-11 S1: emit {@link ProviderProfileUpdatedEvent}. */
    public void updateProfile(String newName, String newDescription, RetryPolicy newPolicy,
                              CallbackUrl newCallbackUrl) {
        this.name = requireNonBlank(newName, "name");
        this.description = newDescription;
        this.retryPolicy = Objects.requireNonNull(newPolicy, "retryPolicy");
        this.callbackUrl = newCallbackUrl;
        registerEvent(ProviderProfileUpdatedEvent.of(this.id, this.tenantId));
    }

    public void deactivate() {
        if (this.status == ProviderStatus.INACTIVE) {
            throw new ProviderAlreadyInactiveException(this.id);
        }
        this.status = ProviderStatus.INACTIVE;
        registerEvent(ProviderDeactivatedEvent.of(this.id, this.tenantId));
    }

    public void reactivate() {
        this.status = ProviderStatus.ACTIVE;
    }

    // ---- Getters -----------------------------------------------------------

    public ProviderId id() { return id; }
    public TenantId tenantId() { return tenantId; }
    public ProviderCode providerCode() { return providerCode; }
    public String name() { return name; }
    public String description() { return description; }
    public ApiKeyHash apiKeyHash() { return apiKeyHash; }
    public ApiKeyPrefix apiKeyPrefix() { return apiKeyPrefix; }
    public RetryPolicy retryPolicy() { return retryPolicy; }
    public Optional<CallbackUrl> callbackUrl() { return Optional.ofNullable(callbackUrl); }
    public ProviderStatus status() { return status; }

    private static String requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return v.trim();
    }
}
