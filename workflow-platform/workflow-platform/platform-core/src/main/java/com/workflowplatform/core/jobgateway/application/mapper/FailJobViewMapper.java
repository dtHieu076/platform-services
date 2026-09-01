package com.workflowplatform.core.jobgateway.application.mapper;

import com.workflowplatform.core.jobgateway.application.view.FailJobView;
import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;

public final class FailJobViewMapper {
    public FailJobView toView(JobGatewayCommandResult result) {
        return new FailJobView(result.jobKey().value(), result.status(), result.retryRemaining(), result.incidentCreated(), result.incidentId());
    }
}
