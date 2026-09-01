package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.application.query.ListServiceHealthChecksQuery;
import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
import com.workflowplatform.core.integration.domain.model.ServiceHealthCheck;
import java.util.List;

public interface ServiceHealthCheckRepositoryPort {
    ServiceHealthCheck save(ServiceHealthCheck healthCheck);
    List<ServiceHealthCheckView> list(ListServiceHealthChecksQuery query);
}
