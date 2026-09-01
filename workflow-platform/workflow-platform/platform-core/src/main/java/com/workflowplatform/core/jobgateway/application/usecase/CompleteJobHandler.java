package com.workflowplatform.core.jobgateway.application.usecase;

import com.workflowplatform.core.jobgateway.application.command.CompleteJobCommand;
import com.workflowplatform.core.jobgateway.application.mapper.CompleteJobViewMapper;
import com.workflowplatform.core.jobgateway.application.port.in.CompleteJobUseCase;
import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.application.port.out.RateLimitPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.view.CompleteJobView;
import com.workflowplatform.core.jobgateway.domain.policy.JobCompletionPolicy;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.WorkerId;

public final class CompleteJobHandler implements CompleteJobUseCase {
    private final ServiceCredentialAuthenticationPort authentication;
    private final JobCommandPort jobs;
    private final RateLimitPort rateLimit;
    private final JobCompletionPolicy policy;
    private final CompleteJobViewMapper mapper;

    public CompleteJobHandler(ServiceCredentialAuthenticationPort authentication, JobCommandPort jobs, RateLimitPort rateLimit,
            JobCompletionPolicy policy, CompleteJobViewMapper mapper) {
        this.authentication = authentication;
        this.jobs = jobs;
        this.rateLimit = rateLimit;
        this.policy = policy;
        this.mapper = mapper;
    }

    @Override
    public CompleteJobView execute(CompleteJobCommand command) {
        var principal = authentication.authenticate(ApiKey.of(command.apiKey()), command.environment());
        rateLimit.check(principal, "job.complete");
        var jobKey = JobKey.of(command.jobKey());
        policy.validate(jobKey, WorkerId.of(command.workerId()));
        return mapper.toView(jobs.complete(jobKey, command.variables()));
    }
}
