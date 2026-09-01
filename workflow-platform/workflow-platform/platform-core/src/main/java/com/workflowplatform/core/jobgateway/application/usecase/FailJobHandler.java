package com.workflowplatform.core.jobgateway.application.usecase;

import com.workflowplatform.core.jobgateway.application.command.FailJobCommand;
import com.workflowplatform.core.jobgateway.application.mapper.FailJobViewMapper;
import com.workflowplatform.core.jobgateway.application.port.in.FailJobUseCase;
import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.application.port.out.RateLimitPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.view.FailJobView;
import com.workflowplatform.core.jobgateway.domain.policy.JobFailurePolicy;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.domain.valueobject.WorkerId;

public final class FailJobHandler implements FailJobUseCase {
    private final ServiceCredentialAuthenticationPort authentication;
    private final JobCommandPort jobs;
    private final RateLimitPort rateLimit;
    private final JobFailurePolicy policy;
    private final FailJobViewMapper mapper;

    public FailJobHandler(ServiceCredentialAuthenticationPort authentication, JobCommandPort jobs, RateLimitPort rateLimit,
            JobFailurePolicy policy, FailJobViewMapper mapper) {
        this.authentication = authentication;
        this.jobs = jobs;
        this.rateLimit = rateLimit;
        this.policy = policy;
        this.mapper = mapper;
    }

    @Override
    public FailJobView execute(FailJobCommand command) {
        var principal = authentication.authenticate(ApiKey.of(command.apiKey()), command.environment());
        rateLimit.check(principal, "job.fail");
        var jobKey = JobKey.of(command.jobKey());
        policy.validate(jobKey, WorkerId.of(command.workerId()));
        return mapper.toView(jobs.fail(jobKey, command.errorMessage(), command.errorDetails(), RetryBackoff.of(command.retryBackoffMs())));
    }
}
