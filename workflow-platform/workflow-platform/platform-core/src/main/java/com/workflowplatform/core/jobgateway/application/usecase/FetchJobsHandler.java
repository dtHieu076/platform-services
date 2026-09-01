package com.workflowplatform.core.jobgateway.application.usecase;
import com.workflowplatform.core.jobgateway.application.command.FetchJobsCommand;
import com.workflowplatform.core.jobgateway.application.mapper.FetchJobsViewMapper;
import com.workflowplatform.core.jobgateway.application.port.in.FetchJobsUseCase;
import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.application.port.out.RateLimitPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceWorkerAuthorizationPort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerLifecyclePort;
import com.workflowplatform.core.jobgateway.application.view.FetchJobsView;
import com.workflowplatform.core.jobgateway.domain.policy.WorkerAuthorizationPolicy;
import com.workflowplatform.core.jobgateway.domain.policy.WorkerFetchPolicy;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.LongPollTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.HashSet;
public final class FetchJobsHandler implements FetchJobsUseCase {
    private final ServiceCredentialAuthenticationPort authentication;
    private final ServiceWorkerAuthorizationPort authorization;
    private final WorkerLifecyclePort workers;
    private final JobCommandPort jobs;
    private final RateLimitPort rateLimit;
    private final WorkerAuthorizationPolicy authorizationPolicy;
    private final WorkerFetchPolicy fetchPolicy;
    private final FetchJobsViewMapper mapper;
    public FetchJobsHandler(ServiceCredentialAuthenticationPort authentication, ServiceWorkerAuthorizationPort authorization,
            WorkerLifecyclePort workers, JobCommandPort jobs, RateLimitPort rateLimit,
            WorkerAuthorizationPolicy authorizationPolicy, WorkerFetchPolicy fetchPolicy, FetchJobsViewMapper mapper) {
        this.authentication = authentication;
        this.authorization = authorization;
        this.workers = workers;
        this.jobs = jobs;
        this.rateLimit = rateLimit;
        this.authorizationPolicy = authorizationPolicy;
        this.fetchPolicy = fetchPolicy;
        this.mapper = mapper;
    }
    @Override
    public FetchJobsView execute(FetchJobsCommand command) {
        var principal = authentication.authenticate(ApiKey.of(command.apiKey()), command.environment());
        rateLimit.check(principal, "jobs.fetch");
        var worker = workers.findActive(command.workerId())
                .orElseThrow(() -> new IllegalStateException("worker not registered"));
        if (!worker.serviceId().equals(principal.serviceId().value())
                || !worker.environmentId().equals(principal.environmentId())) {
            throw new IllegalStateException("worker owner mismatch");
        }
        var topics = command.topicNames().stream().map(TopicName::of).toList();
        var grants = authorization.evaluateTopicGrants(principal, topics);
        authorizationPolicy.requireAtLeastOneGrantedTopic(grants);
        var registered = new HashSet<>(worker.grantedTopics());
        var grantedTopics = grants.stream()
                .filter(g -> g.granted() && registered.contains(g.topicName().value()))
                .map(g -> g.topicName())
                .toList();
        authorizationPolicy.requireAtLeastOneGrantedTopic(
                grantedTopics.stream().map(com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant::granted).toList());
        var activated = jobs.fetch(grantedTopics, fetchPolicy.normalizeMaxJobs(command.maxJobs()),
                JobTimeout.of(command.jobTimeoutMs()), LongPollTimeout.of(command.longPollMs()));
        return mapper.toView(activated);
    }
}
