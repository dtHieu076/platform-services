package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.port.in.ListProvidersUseCase;
import com.reportplatform.core.provider.application.port.out.ProviderReadModel;
import com.reportplatform.core.provider.application.query.ListProvidersQuery;
import com.reportplatform.core.provider.application.view.PageView;
import com.reportplatform.core.provider.application.view.ProviderSummaryView;

import java.util.Objects;

public final class ListProvidersUseCaseImpl implements ListProvidersUseCase {
    private final ProviderReadModel readModel;
    public ListProvidersUseCaseImpl(ProviderReadModel rm) { this.readModel = Objects.requireNonNull(rm); }
    @Override
    public PageView<ProviderSummaryView> execute(ListProvidersQuery q) {
        return readModel.search(Objects.requireNonNull(q, "query"));
    }
}
