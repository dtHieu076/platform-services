package com.reportplatform.core.provider.application.port.in;

import com.reportplatform.core.provider.application.query.ListProvidersQuery;
import com.reportplatform.core.provider.application.view.PageView;
import com.reportplatform.core.provider.application.view.ProviderSummaryView;

public interface ListProvidersUseCase {
    PageView<ProviderSummaryView> execute(ListProvidersQuery query);
}
