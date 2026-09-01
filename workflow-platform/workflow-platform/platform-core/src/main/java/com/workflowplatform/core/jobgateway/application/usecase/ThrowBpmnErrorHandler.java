package com.workflowplatform.core.jobgateway.application.usecase;

import com.workflowplatform.core.jobgateway.application.command.ThrowBpmnErrorCommand;
import com.workflowplatform.core.jobgateway.application.mapper.ThrowBpmnErrorViewMapper;
import com.workflowplatform.core.jobgateway.application.port.in.ThrowBpmnErrorUseCase;
import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.application.port.out.RateLimitPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.view.ThrowBpmnErrorView;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.BpmnErrorCode;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;

public final class ThrowBpmnErrorHandler implements ThrowBpmnErrorUseCase {
    private final ServiceCredentialAuthenticationPort authentication;
    private final JobCommandPort jobs;
    private final RateLimitPort rateLimit;
    private final ThrowBpmnErrorViewMapper mapper;

    public ThrowBpmnErrorHandler(ServiceCredentialAuthenticationPort authentication, JobCommandPort jobs, RateLimitPort rateLimit,
            ThrowBpmnErrorViewMapper mapper) {
        this.authentication = authentication;
        this.jobs = jobs;
        this.rateLimit = rateLimit;
        this.mapper = mapper;
    }

    @Override
    public ThrowBpmnErrorView execute(ThrowBpmnErrorCommand command) {
        var principal = authentication.authenticate(ApiKey.of(command.apiKey()), command.environment());
        rateLimit.check(principal, "job.bpmn-error");
        var result = jobs.throwBpmnError(JobKey.of(command.jobKey()), BpmnErrorCode.of(command.errorCode()).value(), command.errorMessage(), command.variables());
        return mapper.toView(result);
    }
}
