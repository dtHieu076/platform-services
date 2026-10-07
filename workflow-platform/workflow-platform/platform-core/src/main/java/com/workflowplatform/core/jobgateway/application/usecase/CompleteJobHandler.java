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
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CompleteJobHandler implements CompleteJobUseCase {

  private static final Logger LOG = LoggerFactory.getLogger(CompleteJobHandler.class);

  private final ServiceCredentialAuthenticationPort authentication;
  private final JobCommandPort jobs;
  private final RateLimitPort rateLimit;
  private final JobCompletionPolicy policy;
  private final CompleteJobViewMapper mapper;

  public CompleteJobHandler(
      ServiceCredentialAuthenticationPort authentication,
      JobCommandPort jobs,
      RateLimitPort rateLimit,
      JobCompletionPolicy policy,
      CompleteJobViewMapper mapper) {

    this.authentication = Objects.requireNonNull(authentication, "authentication");
    this.jobs = Objects.requireNonNull(jobs, "jobs");
    this.rateLimit = Objects.requireNonNull(rateLimit, "rateLimit");
    this.policy = Objects.requireNonNull(policy, "policy");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
  }

  @Override
  public CompleteJobView execute(CompleteJobCommand command) {
    Objects.requireNonNull(command, "command");

    long startedAtNanos = System.nanoTime();
    Map<String, Object> variables = safeVariables(command.variables());

    LOG.info(
        "core_job_complete_started jobKey={} workerId={}"
            + " environment={} variableCount={} variableNames={}",
        command.jobKey(),
        command.workerId(),
        command.environment(),
        variables.size(),
        variableNames(variables));

    try {
      var principal =
          authentication.authenticate(ApiKey.of(command.apiKey()), command.environment());

      LOG.debug(
          "core_job_complete_authenticated jobKey={} workerId={}" + " environment={}",
          command.jobKey(),
          command.workerId(),
          command.environment());

      rateLimit.check(principal, "job.complete");

      LOG.debug(
          "core_job_complete_rate_limit_passed jobKey={}" + " workerId={} environment={}",
          command.jobKey(),
          command.workerId(),
          command.environment());

      JobKey jobKey = JobKey.of(command.jobKey());
      WorkerId workerId = WorkerId.of(command.workerId());

      policy.validate(jobKey, workerId);

      LOG.debug(
          "core_job_complete_policy_passed jobKey={}" + " workerId={} variableCount={}",
          command.jobKey(),
          command.workerId(),
          variables.size());

      var result = jobs.complete(jobKey, variables);
      CompleteJobView view = mapper.toView(result);

      LOG.info(
          "core_job_complete_succeeded jobKey={} workerId={}"
              + " environment={} variableCount={}"
              + " variableNames={} elapsedMs={}",
          command.jobKey(),
          command.workerId(),
          command.environment(),
          variables.size(),
          variableNames(variables),
          elapsedMillis(startedAtNanos));

      return view;
    } catch (RuntimeException exception) {
      LOG.error(
          "core_job_complete_failed jobKey={} workerId={}"
              + " environment={} variableCount={}"
              + " variableNames={} elapsedMs={}"
              + " errorType={} errorMessage={}",
          command.jobKey(),
          command.workerId(),
          command.environment(),
          variables.size(),
          variableNames(variables),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      throw exception;
    }
  }

  private static Map<String, Object> safeVariables(Map<String, Object> variables) {

    return variables == null ? Map.of() : variables;
  }

  private static Set<String> variableNames(Map<String, Object> variables) {

    if (variables == null || variables.isEmpty()) {
      return Set.of();
    }

    return new TreeSet<>(variables.keySet());
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }
}
