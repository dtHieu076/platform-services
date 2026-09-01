package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceLookupView;
import java.util.List;

public interface LookupServicesUseCase {
    List<ServiceLookupView> execute(LookupServicesQuery query);
}
