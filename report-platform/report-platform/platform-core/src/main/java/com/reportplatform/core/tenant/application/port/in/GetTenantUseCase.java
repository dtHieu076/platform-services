package com.reportplatform.core.tenant.application.port.in;

import com.reportplatform.core.tenant.application.query.GetTenantQuery;
import com.reportplatform.core.tenant.application.view.TenantDetailView;

public interface GetTenantUseCase {
    TenantDetailView execute(GetTenantQuery query);
}
