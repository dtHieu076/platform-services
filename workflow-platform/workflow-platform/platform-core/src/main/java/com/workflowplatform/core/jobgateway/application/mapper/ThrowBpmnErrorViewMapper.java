package com.workflowplatform.core.jobgateway.application.mapper;

import com.workflowplatform.core.jobgateway.application.view.ThrowBpmnErrorView;
import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;

public final class ThrowBpmnErrorViewMapper {
    public ThrowBpmnErrorView toView(JobGatewayCommandResult result) {
        return new ThrowBpmnErrorView(result.jobKey().value(), result.status(), result.errorCode(), result.occurredAt());
    }
}
