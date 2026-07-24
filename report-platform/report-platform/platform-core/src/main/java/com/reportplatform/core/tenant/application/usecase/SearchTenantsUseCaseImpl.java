package com.reportplatform.core.tenant.application.usecase;

import com.reportplatform.core.tenant.application.port.in.SearchTenantsUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantReadModel;
import com.reportplatform.core.tenant.application.query.SearchTenantsQuery;
import com.reportplatform.core.tenant.application.view.PageView;
import com.reportplatform.core.tenant.application.view.TenantSummaryView;

import java.util.Objects;

public final class SearchTenantsUseCaseImpl implements SearchTenantsUseCase {

    private final TenantReadModel readModel;

    public SearchTenantsUseCaseImpl(TenantReadModel readModel) {
        this.readModel = Objects.requireNonNull(readModel, "readModel");
    }

    @Override
    public PageView<TenantSummaryView> execute(SearchTenantsQuery query) {
        return readModel.search(Objects.requireNonNull(query, "query"));
    }
}
