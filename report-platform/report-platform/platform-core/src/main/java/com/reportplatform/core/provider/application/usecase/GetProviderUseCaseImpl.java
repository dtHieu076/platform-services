package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.port.in.GetProviderUseCase;
import com.reportplatform.core.provider.application.port.out.ProviderReadModel;
import com.reportplatform.core.provider.application.query.GetProviderQuery;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.exception.ProviderNotFoundException;
import com.reportplatform.core.provider.domain.model.ProviderId;

import java.util.Objects;

public final class GetProviderUseCaseImpl implements GetProviderUseCase {
    private final ProviderReadModel readModel;
    public GetProviderUseCaseImpl(ProviderReadModel rm) { this.readModel = Objects.requireNonNull(rm); }
    @Override
    public ProviderView execute(GetProviderQuery q) {
        Objects.requireNonNull(q, "query");
        ProviderId id = ProviderId.of(q.providerId());
        return readModel.findDetail(id).orElseThrow(() -> new ProviderNotFoundException(id));
    }
}
