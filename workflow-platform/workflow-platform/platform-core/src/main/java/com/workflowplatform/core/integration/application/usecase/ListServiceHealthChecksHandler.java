package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.ListServiceHealthChecksUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceHealthCheckRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceHealthChecksQuery;
import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
import java.util.List;

public final class ListServiceHealthChecksHandler implements ListServiceHealthChecksUseCase {
    private final ServiceHealthCheckRepositoryPort healthChecks;

    public ListServiceHealthChecksHandler(ServiceHealthCheckRepositoryPort healthChecks) {
        this.healthChecks = healthChecks;
    }

    @Override
    public List<ServiceHealthCheckView> execute(ListServiceHealthChecksQuery query) {
        return healthChecks.list(query);
    }
}
