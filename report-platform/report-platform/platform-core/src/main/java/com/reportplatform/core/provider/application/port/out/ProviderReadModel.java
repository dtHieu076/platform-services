package com.reportplatform.core.provider.application.port.out;

import com.reportplatform.core.provider.application.query.ListProvidersQuery;
import com.reportplatform.core.provider.application.view.PageView;
import com.reportplatform.core.provider.application.view.ProviderSummaryView;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.model.ProviderId;

import java.util.Optional;

public interface ProviderReadModel {
    Optional<ProviderView> findDetail(ProviderId id);
    PageView<ProviderSummaryView> search(ListProvidersQuery query);
}
