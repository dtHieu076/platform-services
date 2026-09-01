package com.workflowplatform.core.jobgateway.application.usecase;
import com.workflowplatform.core.jobgateway.application.command.HeartbeatCommand;
import com.workflowplatform.core.jobgateway.application.mapper.HeartbeatViewMapper;
import com.workflowplatform.core.jobgateway.application.port.in.HeartbeatUseCase;
import com.workflowplatform.core.jobgateway.application.port.out.ActiveJobRegistryPort;
import com.workflowplatform.core.jobgateway.application.port.out.RateLimitPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerLifecyclePort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerTimePort;
import com.workflowplatform.core.jobgateway.application.view.HeartbeatView;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
public final class HeartbeatHandler implements HeartbeatUseCase {
    private final ServiceCredentialAuthenticationPort authentication;
    private final WorkerLifecyclePort workers;
    private final ActiveJobRegistryPort activeJobs;
    private final RateLimitPort rateLimit;
    private final WorkerTimePort time;
    private final HeartbeatViewMapper mapper;
    public HeartbeatHandler(ServiceCredentialAuthenticationPort authentication, WorkerLifecyclePort workers,
            ActiveJobRegistryPort activeJobs, RateLimitPort rateLimit, WorkerTimePort time, HeartbeatViewMapper mapper) {
        this.authentication = authentication;
        this.workers = workers;
        this.activeJobs = activeJobs;
        this.rateLimit = rateLimit;
        this.time = time;
        this.mapper = mapper;
    }
    @Override
    public HeartbeatView execute(HeartbeatCommand command) {
        var principal = authentication.authenticate(ApiKey.of(command.apiKey()), command.environment());
        rateLimit.check(principal, "worker.heartbeat");
        var result = workers.heartbeat(command.workerId(), principal.serviceId().value(), principal.environmentId(),
                command.metadata(), time.now());
        if (!result.acknowledged()) {
            return mapper.toView(false, 0, time.now(), result.requiresReregister());
        }
        int extended = activeJobs.extendDeadlines(command.workerId(), command.activeJobKeys());
        return mapper.toView(true, extended, time.now(), false);
    }
}
