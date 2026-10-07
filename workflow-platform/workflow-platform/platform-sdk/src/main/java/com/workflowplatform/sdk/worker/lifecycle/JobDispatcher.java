package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.CorrelationContext;
import com.workflowplatform.sdk.api.Job;
import com.workflowplatform.sdk.api.JobHandler;
import com.workflowplatform.sdk.api.JobResult;
import com.workflowplatform.sdk.api.exception.BpmnErrorException;
import com.workflowplatform.sdk.api.exception.HandlerMappingException;
import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.api.result.BpmnErrorResult;
import com.workflowplatform.sdk.api.result.CompleteResult;
import com.workflowplatform.sdk.api.result.FailResult;
import com.workflowplatform.sdk.client.job.JobOperations;
import com.workflowplatform.sdk.dto.job.CompleteJobRequest;
import com.workflowplatform.sdk.dto.job.FailJobRequest;
import com.workflowplatform.sdk.dto.job.ThrowBpmnErrorRequest;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs a single {@link Job} through its owning {@link JobHandler} and dispatches the resulting
 * outcome to the Platform.
 *
 * <p>The dispatcher tracks active job keys so the heartbeat loop can report in-flight jobs to the
 * Platform.
 */
public final class JobDispatcher {

  private static final Logger LOG = LoggerFactory.getLogger(JobDispatcher.class);

  private final String workerId;
  private final JobHandler handler;
  private final JobOperations jobOps;
  private final ThreadPoolManager pool;
  private final Set<Long> activeJobKeys = ConcurrentHashMap.newKeySet();

  public JobDispatcher(
      String workerId, JobHandler handler, JobOperations jobOps, ThreadPoolManager pool) {

    this.workerId = Objects.requireNonNull(workerId, "workerId must not be null");
    this.handler = Objects.requireNonNull(handler, "handler must not be null");
    this.jobOps = Objects.requireNonNull(jobOps, "jobOps must not be null");
    this.pool = Objects.requireNonNull(pool, "pool must not be null");
  }

  // -----------------------------------------------------------------
  // Submission
  // -----------------------------------------------------------------

  public void dispatch(Job job) {
    Objects.requireNonNull(job, "job must not be null");

    long jobKey = job.getJobKey().asLong();
    Instant now = Instant.now();

    boolean added = activeJobKeys.add(jobKey);

    LOG.info(
        "job_dispatch_submitted workerId={} jobKey={} topic={}"
            + " processInstanceId={} processKey={}"
            + " elementId={} elementInstanceKey={}"
            + " deadline={} remainingLockMs={} retryCount={}"
            + " variableCount={} variableNames={}"
            + " newlyTracked={} activeJobCount={}",
        workerId,
        jobKey,
        job.getTopicName(),
        job.getProcessInstanceId(),
        job.getProcessKey(),
        job.getElementId(),
        job.getElementInstanceKey(),
        job.getDeadline(),
        remainingLockMillis(job.getDeadline(), now),
        job.getRetryCount(),
        variableCount(job.getVariables()),
        variableNames(job.getVariables()),
        added,
        activeJobKeys.size());

    if (!added) {
      LOG.warn(
          "job_dispatch_duplicate_tracking workerId={} jobKey={}" + " topic={} activeJobCount={}",
          workerId,
          jobKey,
          job.getTopicName(),
          activeJobKeys.size());
    }

    try {
      pool.submit(() -> processOne(job));

      LOG.debug(
          "job_dispatch_queued workerId={} jobKey={}" + " activeJobCount={} remainingLockMs={}",
          workerId,
          jobKey,
          activeJobKeys.size(),
          remainingLockMillis(job.getDeadline(), Instant.now()));
    } catch (RuntimeException exception) {
      activeJobKeys.remove(jobKey);

      LOG.error(
          "job_dispatch_queue_failed workerId={} jobKey={}"
              + " activeJobCount={} errorType={} errorMessage={}",
          workerId,
          jobKey,
          activeJobKeys.size(),
          exception.getClass().getSimpleName(),
          exception.getMessage(),
          exception);

      throw exception;
    }
  }

  // -----------------------------------------------------------------
  // Query used by HeartbeatLoop
  // -----------------------------------------------------------------

  public Set<Long> getActiveJobKeys() {
    return Set.copyOf(activeJobKeys);
  }

  // -----------------------------------------------------------------
  // Single-job lifecycle
  // -----------------------------------------------------------------

  private void processOne(Job job) {
    long jobKey = job.getJobKey().asLong();
    String correlationId = job.getCorrelationId();
    long processingStartedAtNanos = System.nanoTime();

    try (var scope =
        correlationId != null
            ? CorrelationContext.set(correlationId)
            : CorrelationContext.setIfAbsent()) {

      LOG.info(
          "job_processing_started workerId={} jobKey={} topic={}"
              + " processInstanceId={} elementId={}"
              + " deadline={} remainingLockMs={} retryCount={}"
              + " correlationId={} activeJobCount={}",
          workerId,
          jobKey,
          job.getTopicName(),
          job.getProcessInstanceId(),
          job.getElementId(),
          job.getDeadline(),
          remainingLockMillis(job.getDeadline(), Instant.now()),
          job.getRetryCount(),
          CorrelationContext.current(),
          activeJobKeys.size());

      long handlerStartedAtNanos = System.nanoTime();
      JobResult result = invokeHandler(job);
      long handlerElapsedMs = elapsedMillis(handlerStartedAtNanos);

      LOG.info(
          "job_handler_finished workerId={} jobKey={} topic={}"
              + " resultType={} handlerElapsedMs={}"
              + " deadline={} remainingLockMs={}"
              + " outputVariableCount={} outputVariableNames={}",
          workerId,
          jobKey,
          job.getTopicName(),
          result.getClass().getSimpleName(),
          handlerElapsedMs,
          job.getDeadline(),
          remainingLockMillis(job.getDeadline(), Instant.now()),
          outputVariableCount(result),
          outputVariableNames(result));

      reportResult(job, result);
    } finally {
      boolean removed = activeJobKeys.remove(jobKey);
      pool.jobFinished();

      LOG.info(
          "job_processing_finished workerId={} jobKey={} topic={}"
              + " totalElapsedMs={} deadline={}"
              + " remainingLockMs={} removedFromActiveSet={}"
              + " activeJobCount={}",
          workerId,
          jobKey,
          job.getTopicName(),
          elapsedMillis(processingStartedAtNanos),
          job.getDeadline(),
          remainingLockMillis(job.getDeadline(), Instant.now()),
          removed,
          activeJobKeys.size());
    }
  }

  private JobResult invokeHandler(Job job) {
    long jobKey = job.getJobKey().asLong();

    LOG.debug(
        "job_handler_started workerId={} jobKey={} handlerType={}"
            + " deadline={} remainingLockMs={}",
        workerId,
        jobKey,
        handler.getClass().getName(),
        job.getDeadline(),
        remainingLockMillis(job.getDeadline(), Instant.now()));

    try {
      JobResult result = handler.handle(job);

      if (result == null) {
        LOG.error(
            "job_handler_returned_null workerId={} jobKey={}" + " action=convert_to_fail",
            workerId,
            jobKey);

        return JobResult.fail(
            "Handler returned null. Return an explicit JobResult "
                + "(complete / fail / bpmnError).");
      }

      return result;
    } catch (BpmnErrorException exception) {
      LOG.info(
          "job_handler_bpmn_error workerId={} jobKey={}"
              + " errorCode={} variableCount={} variableNames={}",
          workerId,
          jobKey,
          exception.getErrorCode(),
          variableCount(exception.getVariables()),
          variableNames(exception.getVariables()));

      return JobResult.bpmnError(exception.getErrorCode(), exception.getMessage())
          .withVariables(exception.getVariables());
    } catch (HandlerMappingException exception) {
      LOG.error(
          "job_handler_mapping_failed workerId={} jobKey={}" + " errorType={} errorMessage={}",
          workerId,
          jobKey,
          exception.getClass().getSimpleName(),
          exception.getMessage(),
          exception);

      return JobResult.fail(exception.getMessage()).withErrorDetails(stackTrace(exception));
    } catch (RuntimeException exception) {
      LOG.error(
          "job_handler_failed workerId={} jobKey={}" + " errorType={} errorMessage={}",
          workerId,
          jobKey,
          exception.getClass().getSimpleName(),
          exception.getMessage(),
          exception);

      return JobResult.fail(exception.getClass().getSimpleName() + ": " + exception.getMessage())
          .withErrorDetails(stackTrace(exception));
    }
  }

  // -----------------------------------------------------------------
  // Reporting
  // -----------------------------------------------------------------

  private void reportResult(Job job, JobResult result) {
    long jobKey = job.getJobKey().asLong();
    long reportStartedAtNanos = System.nanoTime();

    LOG.info(
        "job_result_report_started workerId={} jobKey={} topic={}"
            + " resultType={} deadline={} remainingLockMs={}"
            + " variableCount={} variableNames={}",
        workerId,
        jobKey,
        job.getTopicName(),
        result.getClass().getSimpleName(),
        job.getDeadline(),
        remainingLockMillis(job.getDeadline(), Instant.now()),
        outputVariableCount(result),
        outputVariableNames(result));

    try {
      if (result instanceof CompleteResult completeResult) {
        reportComplete(jobKey, completeResult);
      } else if (result instanceof FailResult failResult) {
        reportFail(jobKey, failResult);
      } else if (result instanceof BpmnErrorResult bpmnErrorResult) {
        reportBpmnError(jobKey, bpmnErrorResult);
      } else {
        reportUnknownResult(jobKey, result);
      }

      LOG.info(
          "job_result_report_succeeded workerId={} jobKey={} topic={}"
              + " resultType={} elapsedMs={} deadline={}"
              + " remainingLockMs={}",
          workerId,
          jobKey,
          job.getTopicName(),
          result.getClass().getSimpleName(),
          elapsedMillis(reportStartedAtNanos),
          job.getDeadline(),
          remainingLockMillis(job.getDeadline(), Instant.now()));
    } catch (PlatformException exception) {
      LOG.error(
          "job_result_report_failed workerId={} jobKey={} topic={}"
              + " resultType={} elapsedMs={}"
              + " deadline={} remainingLockMs={}"
              + " httpStatus={} errorCode={}"
              + " errorType={} errorMessage={}"
              + " activeJobCount={}",
          workerId,
          jobKey,
          job.getTopicName(),
          result.getClass().getSimpleName(),
          elapsedMillis(reportStartedAtNanos),
          job.getDeadline(),
          remainingLockMillis(job.getDeadline(), Instant.now()),
          exception.getHttpStatus(),
          exception.getErrorCode(),
          exception.getClass().getSimpleName(),
          exception.getMessage(),
          activeJobKeys.size(),
          exception);
    }
  }

  private void reportComplete(long jobKey, CompleteResult result) {
    Map<String, Object> variables = result.getVariables();

    LOG.debug(
        "job_complete_request workerId={} jobKey={}" + " variableCount={} variableNames={}",
        workerId,
        jobKey,
        variableCount(variables),
        variableNames(variables));

    jobOps.complete(
        jobKey, CompleteJobRequest.builder().workerId(workerId).variables(variables).build());
  }

  private void reportFail(long jobKey, FailResult result) {
    Long backoffMs = result.getRetryBackoff() == null ? null : result.getRetryBackoff().toMillis();

    LOG.debug(
        "job_fail_request workerId={} jobKey={} retryBackoffMs={}", workerId, jobKey, backoffMs);

    jobOps.fail(
        jobKey,
        FailJobRequest.builder()
            .workerId(workerId)
            .errorMessage(result.getErrorMessage())
            .errorDetails(result.getErrorDetails())
            .retryBackoffMs(backoffMs)
            .build());
  }

  private void reportBpmnError(long jobKey, BpmnErrorResult result) {
    LOG.debug(
        "job_bpmn_error_request workerId={} jobKey={}"
            + " errorCode={} variableCount={} variableNames={}",
        workerId,
        jobKey,
        result.getErrorCode(),
        variableCount(result.getVariables()),
        variableNames(result.getVariables()));

    jobOps.throwBpmnError(
        jobKey,
        ThrowBpmnErrorRequest.builder()
            .workerId(workerId)
            .errorCode(result.getErrorCode())
            .errorMessage(result.getErrorMessage())
            .variables(result.getVariables())
            .build());
  }

  private void reportUnknownResult(long jobKey, JobResult result) {
    LOG.error(
        "job_result_unknown workerId={} jobKey={}" + " resultClass={} action=report_fail",
        workerId,
        jobKey,
        result.getClass().getName());

    jobOps.fail(
        jobKey,
        FailJobRequest.builder()
            .workerId(workerId)
            .errorMessage("Unknown JobResult subtype: " + result.getClass().getName())
            .build());
  }

  // -----------------------------------------------------------------
  // Diagnostic helpers
  // -----------------------------------------------------------------

  private static int outputVariableCount(JobResult result) {
    return outputVariables(result).size();
  }

  private static Set<String> outputVariableNames(JobResult result) {
    return variableNames(outputVariables(result));
  }

  private static Map<String, Object> outputVariables(JobResult result) {
    if (result instanceof CompleteResult completeResult) {
      return safeVariables(completeResult.getVariables());
    }

    if (result instanceof BpmnErrorResult bpmnErrorResult) {
      return safeVariables(bpmnErrorResult.getVariables());
    }

    return Map.of();
  }

  private static Map<String, Object> safeVariables(Map<String, Object> variables) {

    return variables == null ? Map.of() : variables;
  }

  private static int variableCount(Map<String, Object> variables) {
    return variables == null ? 0 : variables.size();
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

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }

  private static String stackTrace(Throwable throwable) {
    var writer = new java.io.StringWriter();

    try (var printWriter = new java.io.PrintWriter(writer)) {
      throwable.printStackTrace(printWriter);
    }

    return writer.toString();
  }
}
