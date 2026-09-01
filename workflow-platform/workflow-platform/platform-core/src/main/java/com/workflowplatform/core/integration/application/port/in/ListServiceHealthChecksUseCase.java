package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.query.ListServiceHealthChecksQuery;
import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
import java.util.List;

public interface ListServiceHealthChecksUseCase {
    List<ServiceHealthCheckView> execute(ListServiceHealthChecksQuery query);
}
