package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.ListServicesUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.view.ServicePageView;

public final class ListServicesHandler implements ListServicesUseCase {
    private final ServiceQueryPort queries;

    public ListServicesHandler(ServiceQueryPort queries) {
        this.queries = queries;
    }

    @Override
    public ServicePageView execute(ListServicesQuery query) {
        return queries.list(query);
    }
}
