package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.view.ServicePageView;

public interface ListServicesUseCase {
    ServicePageView execute(ListServicesQuery query);
}
