package com.reportplatform.core.reportdefinition.infrastructure.provider;

import com.reportplatform.core.provider.application.port.in.GetProviderUseCase;
import com.reportplatform.core.provider.application.query.GetProviderQuery;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.reportdefinition.application.port.out.ProviderLookupPort;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 cross-feature adapter: reportdefinition.infrastructure gọi provider public in-port
 * (GetProviderUseCase). Trả ProviderInfo (id, tenantId, active). Không tồn tại -> empty.
 * So khớp status bằng .name() để không rò enum provider.
 */
public final class ProviderLookupAdapter implements ProviderLookupPort {
    private final GetProviderUseCase getProviderUseCase;

    public ProviderLookupAdapter(GetProviderUseCase getProviderUseCase) {
        this.getProviderUseCase = Objects.requireNonNull(getProviderUseCase, "getProviderUseCase");
    }

    @Override
    public Optional<ProviderInfo> lookup(UUID providerId) {
        try {
            ProviderView v = getProviderUseCase.execute(new GetProviderQuery(providerId));
            return Optional.of(new ProviderInfo(v.id(), v.tenantId(), "ACTIVE".equals(v.status().name())));
        } catch (RuntimeException ex) {
            return Optional.empty();   // không tồn tại / lỗi đọc -> coi như không hợp lệ
        }
    }
}
