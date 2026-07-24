package com.reportplatform.core.tenant.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.application.port.in.GetTenantUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantReadModel;
import com.reportplatform.core.tenant.application.query.GetTenantQuery;
import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.domain.exception.TenantNotFoundException;

import java.util.Objects;

public final class GetTenantUseCaseImpl implements GetTenantUseCase {

    private final TenantReadModel readModel;

    public GetTenantUseCaseImpl(TenantReadModel readModel) {
        this.readModel = Objects.requireNonNull(readModel, "readModel");
    }

    @Override
    public TenantDetailView execute(GetTenantQuery query) {
        Objects.requireNonNull(query, "query");
        TenantId id = TenantId.of(query.tenantId());
        return readModel.findDetail(id).orElseThrow(() -> new TenantNotFoundException(id));
    }
}
