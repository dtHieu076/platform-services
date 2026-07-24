package com.reportplatform.core.tenant.application.port.in;

import com.reportplatform.core.tenant.application.query.SearchTenantsQuery;
import com.reportplatform.core.tenant.application.view.PageView;
import com.reportplatform.core.tenant.application.view.TenantSummaryView;

public interface SearchTenantsUseCase {
    PageView<TenantSummaryView> execute(SearchTenantsQuery query);
}
