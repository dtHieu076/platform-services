package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.query.CheckServiceAvailabilityQuery;
import com.workflowplatform.core.integration.application.view.ServiceAvailabilityView;

public interface CheckServiceAvailabilityUseCase {

    ServiceAvailabilityView execute(
            CheckServiceAvailabilityQuery query
    );
}