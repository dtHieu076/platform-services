package com.workflowplatform.core.jobgateway.application.mapper;

import com.workflowplatform.core.jobgateway.application.view.CompleteJobView;
import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;

public final class CompleteJobViewMapper {
    public CompleteJobView toView(JobGatewayCommandResult result) {
        return new CompleteJobView(result.jobKey().value(), result.status(), result.occurredAt());
    }
}
