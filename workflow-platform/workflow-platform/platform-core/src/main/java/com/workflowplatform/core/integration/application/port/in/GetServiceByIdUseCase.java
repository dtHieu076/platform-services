package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;

public interface GetServiceByIdUseCase {
    ServiceDetailView execute(GetServiceByIdQuery query);
}
