package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.integration.application.view.ServiceLookupView;
import com.workflowplatform.core.integration.application.view.ServicePageView;
import java.util.List;

public interface ServiceQueryPort {
    ServicePageView list(ListServicesQuery query);
    ServiceDetailView detail(GetServiceByIdQuery query);
    List<ServiceLookupView> lookup(LookupServicesQuery query);
}
