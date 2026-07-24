package com.reportplatform.core.provider.application.port.out;

import com.reportplatform.core.provider.domain.model.Provider;
import com.reportplatform.core.provider.domain.model.ProviderCode;
import com.reportplatform.core.provider.domain.model.ProviderId;
import com.reportplatform.core.shared.domain.vo.ApiKeyPrefix;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Optional;

public interface ProviderRepository {
    Optional<Provider> findById(ProviderId id);
    Optional<Provider> findByApiKeyPrefix(ApiKeyPrefix prefix);
    boolean existsByTenantAndCode(TenantId tenantId, ProviderCode code);
    Provider save(Provider provider);
}
