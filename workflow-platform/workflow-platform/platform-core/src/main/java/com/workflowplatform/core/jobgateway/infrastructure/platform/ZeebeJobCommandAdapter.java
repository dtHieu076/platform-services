package com.workflowplatform.core.jobgateway.infrastructure.platform;

import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.application.port.out.ProcessInstanceLookupPort;
import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.LongPollTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.ActivateJobsResponse;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public final class ZeebeJobCommandAdapter implements JobCommandPort {

  private static final Logger LOG = LoggerFactory.getLogger(ZeebeJobCommandAdapter.class);

  private final ZeebeClient zeebeClient;
  private final ZeebeExceptionTranslator exceptions;
  private final ProcessInstanceLookupPort processInstances;
  private final Clock clock;
  private final ExecutorService activateExecutor;

  public ZeebeJobCommandAdapter(
      ZeebeClient zeebeClient,
      ZeebeExceptionTranslator exceptions,
      ProcessInstanceLookupPort processInstances,
      Clock clock,
      @Value("${platform.zeebe.activate-executor-size:16}") int activatePoolSize) {
    this.zeebeClient = zeebeClient;
    this.exceptions = exceptions;
    this.processInstances = processInstances;
    this.clock = clock;
    this.activateExecutor =
        Executors.newFixedThreadPool(
            activatePoolSize,
            new ThreadFactory() {
              private final AtomicInteger counter = new AtomicInteger(1);

              @Override
              public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "zeebe-activate-" + counter.getAndIncrement());
                t.setDaemon(true);
                return t;
              }
            });
    LOG.info("zeebe_activate_executor_initialized poolSize={}", activatePoolSize);
  }

  // -----------------------------------------------------------------
  // Lifecycle
  // -----------------------------------------------------------------

  @PreDestroy
  void shutdownExecutor() {
    activateExecutor.shutdownNow();
  }

  // =================================================================
  // Public API — JobCommandPort
  // =================================================================

  // -----------------------------------------------------------------
  // Fetch
  // -----------------------------------------------------------------

  @Override
  public List<ActivatedJob> fetch(
      List<TopicName> topicNames,
      MaxJobs maxJobs,
      JobTimeout jobTimeout,
      LongPollTimeout longPollTimeout) {

    if (topicNames == null || topicNames.isEmpty()) {
      LOG.debug("zeebe_activate_jobs_skipped reason=no_topics");
      return List.of();
    }

    long startedAtNanos = System.nanoTime();

    LOG.debug(
        "zeebe_activate_jobs_started topics={} maxJobs={}"
            + " jobTimeoutMs={} longPollTimeoutMs={}",
        topicValues(topicNames),
        maxJobs.value(),
        jobTimeout.millis(),
        longPollTimeout.millis());

    try {
      List<ActivatedJob> result =
          exceptions.execute(
              "activate jobs",
              () -> activateInParallel(topicNames, maxJobs, jobTimeout, longPollTimeout));

      LOG.debug(
          "zeebe_activate_jobs_succeeded topics={}" + " activatedCount={} elapsedMs={}",
          topicValues(topicNames),
          result.size(),
          elapsedMillis(startedAtNanos));

      return result;
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_activate_jobs_failed topics={} maxJobs={}"
              + " jobTimeoutMs={} longPollTimeoutMs={}"
              + " elapsedMs={} errorType={} errorMessage={}",
          topicValues(topicNames),
          maxJobs.value(),
          jobTimeout.millis(),
          longPollTimeout.millis(),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      throw exception;
    }
  }

  // --- fetch private helpers ---

  private List<ActivatedJob> activateInParallel(
      List<TopicName> topicNames,
      MaxJobs maxJobs,
      JobTimeout jobTimeout,
      LongPollTimeout longPollTimeout) {

    int perTopicBudget = Math.max(1, maxJobs.value() / topicNames.size());
    Duration lockDuration = Duration.ofMillis(jobTimeout.millis());
    Duration requestTimeout = Duration.ofMillis(longPollTimeout.millis());

    List<CompletableFuture<ActivateJobsResponse>> futures = new ArrayList<>(topicNames.size());

    for (TopicName topicName : topicNames) {
      long topicStartedAtNanos = System.nanoTime();

      LOG.debug(
          "zeebe_activate_topic_started topic={}"
              + " maxJobs={} lockDurationMs={}"
              + " requestTimeoutMs={}",
          topicName.value(),
          perTopicBudget,
          lockDuration.toMillis(),
          requestTimeout.toMillis());

      CompletableFuture<ActivateJobsResponse> future =
          CompletableFuture.supplyAsync(
              () -> {
                try {
                  ActivateJobsResponse response =
                      zeebeClient
                          .newActivateJobsCommand()
                          .jobType(topicName.value())
                          .maxJobsToActivate(perTopicBudget)
                          .timeout(lockDuration)
                          .requestTimeout(requestTimeout)
                          .send()
                          .join();

                  LOG.debug(
                      "zeebe_activate_topic_succeeded topic={}" + " activatedCount={} elapsedMs={}",
                      topicName.value(),
                      response == null || response.getJobs() == null
                          ? 0
                          : response.getJobs().size(),
                      elapsedMillis(topicStartedAtNanos));

                  return response;
                } catch (RuntimeException exception) {
                  LOG.warn(
                      "zeebe_activate_topic_failed topic={}"
                          + " elapsedMs={} errorType={} errorMessage={}",
                      topicName.value(),
                      elapsedMillis(topicStartedAtNanos),
                      exception.getClass().getName(),
                      exception.getMessage(),
                      exception);

                  throw exception;
                }
              },
              activateExecutor);

      futures.add(future);
    }

    try {
      CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
    } catch (CompletionException exception) {
      LOG.debug(
          "zeebe_activate_batch_partial_failure topics={}", topicValues(topicNames), exception);
    }

    List<ActivatedJob> result = new ArrayList<>();

    for (int index = 0; index < futures.size(); index++) {
      CompletableFuture<ActivateJobsResponse> future = futures.get(index);
      TopicName topicName = topicNames.get(index);

      if (future.isCompletedExceptionally() || future.isCancelled()) {
        LOG.warn(
            "zeebe_activate_topic_result_skipped topic={}" + " exceptional={} cancelled={}",
            topicName.value(),
            future.isCompletedExceptionally(),
            future.isCancelled());

        continue;
      }

      ActivateJobsResponse response = future.getNow(null);

      if (response == null || response.getJobs() == null) {
        continue;
      }

      for (io.camunda.zeebe.client.api.response.ActivatedJob zeebeJob : response.getJobs()) {
        ActivatedJob mapped = mapToDomain(zeebeJob);
        result.add(mapped);

        LOG.info(
            "zeebe_job_activated jobKey={} topic={}"
                + " processInstanceKey={}"
                + " elementInstanceKey={} elementId={}"
                + " deadline={} remainingLockMs={}"
                + " retries={} worker={}"
                + " variableCount={} variableNames={}",
            zeebeJob.getKey(),
            zeebeJob.getType(),
            zeebeJob.getProcessInstanceKey(),
            zeebeJob.getElementInstanceKey(),
            zeebeJob.getElementId(),
            mapped.deadline(),
            remainingLockMillis(mapped.deadline(), clock.instant()),
            zeebeJob.getRetries(),
            zeebeJob.getWorker(),
            mapped.variables().size(),
            variableNames(mapped.variables()));
      }
    }

    return result;
  }

  private ActivatedJob mapToDomain(io.camunda.zeebe.client.api.response.ActivatedJob zeebeJob) {

    UUID processInstanceId = null;

    try {
      processInstanceId =
          processInstances
              .findInstanceIdByZeebeProcessInstanceKey(zeebeJob.getProcessInstanceKey())
              .orElse(null);
    } catch (RuntimeException exception) {
      LOG.debug(
          "zeebe_process_instance_lookup_failed"
              + " processInstanceKey={} jobKey={}"
              + " errorType={} errorMessage={}",
          zeebeJob.getProcessInstanceKey(),
          zeebeJob.getKey(),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);
    }

    Instant deadline = Instant.ofEpochMilli(zeebeJob.getDeadline());

    return new ActivatedJob(
        JobKey.of(zeebeJob.getKey()),
        TopicName.of(zeebeJob.getType()),
        processInstanceId,
        zeebeJob.getBpmnProcessId(),
        zeebeJob.getElementId(),
        null,
        zeebeJob.getVariablesAsMap(),
        deadline,
        zeebeJob.getRetries());
  }

  // -----------------------------------------------------------------
  // Complete
  // -----------------------------------------------------------------

  @Override
  public JobGatewayCommandResult complete(JobKey jobKey, Map<String, Object> variables) {

    Objects.requireNonNull(jobKey, "jobKey");

    Map<String, Object> safeVariables = variables == null ? Map.of() : variables;

    long startedAtNanos = System.nanoTime();

    LOG.info(
        "zeebe_complete_command_started jobKey={}" + " variableCount={} variableNames={}",
        jobKey.value(),
        safeVariables.size(),
        variableNames(safeVariables));

    try {
      JobGatewayCommandResult result =
          exceptions.execute(
              "complete job",
              () -> {
                LOG.debug(
                    "zeebe_complete_command_sending jobKey={}"
                        + " variableCount={} variableNames={}",
                    jobKey.value(),
                    safeVariables.size(),
                    variableNames(safeVariables));

                zeebeClient
                    .newCompleteCommand(jobKey.value())
                    .variables(safeVariables)
                    .send()
                    .join();

                Instant completedAt = clock.instant();

                LOG.info(
                    "zeebe_complete_command_acknowledged jobKey={}"
                        + " variableCount={} variableNames={}"
                        + " completedAt={} elapsedMs={}",
                    jobKey.value(),
                    safeVariables.size(),
                    variableNames(safeVariables),
                    completedAt,
                    elapsedMillis(startedAtNanos));

                return new JobGatewayCommandResult(
                    jobKey, "completed", null, false, null, null, completedAt);
              });

      return result;
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_complete_command_failed jobKey={}"
              + " variableCount={} variableNames={}"
              + " elapsedMs={} errorType={}"
              + " errorMessage={} causeChain={}",
          jobKey.value(),
          safeVariables.size(),
          variableNames(safeVariables),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          causeChain(exception),
          exception);

      throw exception;
    }
  }

  // -----------------------------------------------------------------
  // Fail
  // -----------------------------------------------------------------

  @Override
  public JobGatewayCommandResult fail(
      JobKey jobKey, String errorMessage, String errorDetails, RetryBackoff retryBackoff) {

    Objects.requireNonNull(jobKey, "jobKey");

    long startedAtNanos = System.nanoTime();

    LOG.info(
        "zeebe_fail_command_started jobKey={}" + " retryBackoffPresent={} errorDetailsPresent={}",
        jobKey.value(),
        retryBackoff != null,
        errorDetails != null && !errorDetails.isBlank());

    try {
      return exceptions.execute(
          "fail job",
          () -> {
            String combinedMessage = combineErrorMessage(errorMessage, errorDetails);

            zeebeClient
                .newFailCommand(jobKey.value())
                .retries(0)
                .errorMessage(combinedMessage)
                .send()
                .join();

            Instant failedAt = clock.instant();

            LOG.info(
                "zeebe_fail_command_acknowledged jobKey={}" + " retries=0 failedAt={} elapsedMs={}",
                jobKey.value(),
                failedAt,
                elapsedMillis(startedAtNanos));

            return new JobGatewayCommandResult(jobKey, "failed", 0, false, null, null, failedAt);
          });
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_fail_command_failed jobKey={}"
              + " elapsedMs={} errorType={}"
              + " errorMessage={} causeChain={}",
          jobKey.value(),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          causeChain(exception),
          exception);

      throw exception;
    }
  }

  // -----------------------------------------------------------------
  // Throw BPMN error
  // -----------------------------------------------------------------

  @Override
  public JobGatewayCommandResult throwBpmnError(
      JobKey jobKey, String errorCode, String errorMessage, Map<String, Object> variables) {

    Objects.requireNonNull(jobKey, "jobKey");

    Map<String, Object> safeVariables = variables == null ? Map.of() : variables;

    long startedAtNanos = System.nanoTime();

    LOG.info(
        "zeebe_bpmn_error_command_started jobKey={}"
            + " errorCode={} variableCount={} variableNames={}",
        jobKey.value(),
        errorCode,
        safeVariables.size(),
        variableNames(safeVariables));

    try {
      return exceptions.execute(
          "throw bpmn error",
          () -> {
            zeebeClient
                .newThrowErrorCommand(jobKey.value())
                .errorCode(errorCode)
                .errorMessage(errorMessage == null ? "" : errorMessage)
                .variables(safeVariables)
                .send()
                .join();

            Instant completedAt = clock.instant();

            LOG.info(
                "zeebe_bpmn_error_command_acknowledged"
                    + " jobKey={} errorCode={} completedAt={}"
                    + " elapsedMs={}",
                jobKey.value(),
                errorCode,
                completedAt,
                elapsedMillis(startedAtNanos));

            return new JobGatewayCommandResult(
                jobKey, "bpmn_error_thrown", null, false, null, errorCode, completedAt);
          });
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_bpmn_error_command_failed jobKey={}"
              + " errorCode={} elapsedMs={} errorType={}"
              + " errorMessage={} causeChain={}",
          jobKey.value(),
          errorCode,
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          causeChain(exception),
          exception);

      throw exception;
    }
  }

  // =================================================================
  // Shared private helpers
  // =================================================================

  // --- message composition ---

  private static String combineErrorMessage(String message, String details) {
    if (details == null || details.isBlank()) {
      return message;
    }
    return message + "\n---\n" + details;
  }

  // --- diagnostics ---

  private static List<String> topicValues(List<TopicName> topicNames) {
    if (topicNames == null || topicNames.isEmpty()) {
      return List.of();
    }
    return topicNames.stream().filter(Objects::nonNull).map(TopicName::value).sorted().toList();
  }

  private static Set<String> variableNames(Map<String, Object> variables) {
    if (variables == null || variables.isEmpty()) {
      return Set.of();
    }
    return new TreeSet<>(variables.keySet());
  }

  private static long remainingLockMillis(Instant deadline, Instant now) {
    if (deadline == null) {
      return -1L;
    }
    return deadline.toEpochMilli() - now.toEpochMilli();
  }

  // --- timing ---

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }

  // --- exception diagnostics ---

  private static String causeChain(Throwable throwable) {
    if (throwable == null) {
      return "[]";
    }

    List<String> causes = new ArrayList<>();
    Throwable current = throwable;
    int depth = 0;

    while (current != null && depth < 10) {
      causes.add(current.getClass().getName() + ": " + safeMessage(current));
      current = current.getCause();
      depth++;
    }

    return causes.toString();
  }

  private static String safeMessage(Throwable throwable) {
    String message = throwable.getMessage();
    if (message == null || message.isBlank()) {
      return throwable.getClass().getSimpleName();
    }
    return message;
  }
}
