package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.LookupServicesUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceLookupView;
import java.util.List;

public final class LookupServicesHandler implements LookupServicesUseCase {
    private final ServiceQueryPort queries;

    public LookupServicesHandler(ServiceQueryPort queries) {
        this.queries = queries;
    }

    @Override
    public List<ServiceLookupView> execute(LookupServicesQuery query) {
        return queries.lookup(query);
    }
}
