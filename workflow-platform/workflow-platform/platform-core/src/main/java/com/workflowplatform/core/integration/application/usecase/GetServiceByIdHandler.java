package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.GetServiceByIdUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;

public final class GetServiceByIdHandler implements GetServiceByIdUseCase {
    private final ServiceQueryPort queries;

    public GetServiceByIdHandler(ServiceQueryPort queries) {
        this.queries = queries;
    }

    @Override
    public ServiceDetailView execute(GetServiceByIdQuery query) {
        return queries.detail(query);
    }
}
