package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.exception.BpmnErrorException;
import com.workflowplatform.sdk.api.exception.HandlerMappingException;
import com.workflowplatform.sdk.api.handler.JobHandler;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.BpmnErrorResult;
import com.workflowplatform.sdk.api.result.CompleteResult;
import com.workflowplatform.sdk.api.result.FailResult;
import com.workflowplatform.sdk.api.result.JobResult;
import com.workflowplatform.sdk.api.transport.CorrelationContext;
import com.workflowplatform.sdk.api.transport.JobStream;
import com.workflowplatform.sdk.worker.config.JobContextConfig;
import com.workflowplatform.sdk.worker.context.JobContext;
import com.workflowplatform.sdk.worker.context.JobLogBuffer;
import com.workflowplatform.sdk.worker.context.redaction.LogRedactor;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Trái tim của runtime. Nhận Job từ stream → submit vào ThreadPoolManager → invoke handler → route
 * JobResult → gọi jobStream.reportXxx(...). Track activeJobKeys (Set<Long>) cho heartbeat. Catch
 * BpmnErrorException → chuyển thành BpmnErrorResult. Catch HandlerMappingException → fail với
 * retries=0. Catch RuntimeException khác → fail với stack trace.
 */
public final class JobDispatcher {

  private static final Logger LOG = LoggerFactory.getLogger(JobDispatcher.class);

  private final String workerId;
  private final JobHandler handler;
  private final JobStream jobStream;
  private final ThreadPoolManager pool;
  private final Set<Long> activeJobKeys = ConcurrentHashMap.newKeySet();
  private final JobLogBuffer logBuffer;
  private final LogRedactor logRedactor;
  private final JobContextConfig contextConfig;

  public JobDispatcher(
      String workerId,
      JobHandler handler,
      JobStream jobStream,
      ThreadPoolManager pool,
      JobLogBuffer logBuffer,
      LogRedactor logRedactor,
      JobContextConfig contextConfig) {
    this.workerId = Objects.requireNonNull(workerId, "workerId must not be null");
    this.handler = Objects.requireNonNull(handler, "handler must not be null");
    this.jobStream = Objects.requireNonNull(jobStream, "jobStream must not be null");
    this.pool = Objects.requireNonNull(pool, "pool must not be null");
    this.logBuffer = Objects.requireNonNull(logBuffer, "logBuffer must not be null");
    this.logRedactor = Objects.requireNonNull(logRedactor, "logRedactor must not be null");
    this.contextConfig = Objects.requireNonNull(contextConfig, "contextConfig must not be null");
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

  public int availableCapacity() {
    return pool.availableCapacity();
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
                : CorrelationContext.setIfAbsent();
        var ctxScope =
            contextConfig.enabled() ? JobContext.set(job, logBuffer) : JobContext.Scope.noop()) {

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

      jobStream.reportCapacity(pool.availableCapacity());

      LOG.info(
          "job_processing_finished workerId={} jobKey={} topic={}"
              + " totalElapsedMs={} deadline={}"
              + " remainingLockMs={} removedFromActiveSet={}"
              + " activeJobCount={} reportedCapacity={}",
          workerId,
          jobKey,
          job.getTopicName(),
          elapsedMillis(processingStartedAtNanos),
          job.getDeadline(),
          remainingLockMillis(job.getDeadline(), Instant.now()),
          removed,
          activeJobKeys.size(),
          pool.availableCapacity());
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
          "job_handler_mapping_failed workerId={} jobKey={} errorType={} errorMessage={}",
          workerId,
          jobKey,
          exception.getClass().getSimpleName(),
          exception.getMessage(),
          exception);
      return buildFailResult(job, exception);
    } catch (RuntimeException exception) {
      LOG.error(
          "job_handler_failed workerId={} jobKey={} errorType={} errorMessage={}",
          workerId,
          jobKey,
          exception.getClass().getSimpleName(),
          exception.getMessage(),
          exception);
      return buildFailResult(job, exception);
    }
  }

  // -----------------------------------------------------------------
  // Reporting
  // -----------------------------------------------------------------

  private FailResult buildFailResult(Job job, RuntimeException ex) {
    Long durationMs = JobContext.current().map(ctx -> ctx.elapsed().toMillis()).orElse(null);

    List<FailResult.StackTraceFrame> frames =
        java.util.Arrays.stream(ex.getStackTrace())
            .map(
                f ->
                    new FailResult.StackTraceFrame(
                        f.getClassName(), f.getMethodName(), f.getFileName(), f.getLineNumber()))
            .toList();

    List<String> redactedLogs =
        JobContext.current()
            .map(ctx -> ctx.buffer().recent(job.getJobKey(), contextConfig.maxLinesPerJob()))
            .orElse(List.of())
            .stream()
            .map(JobDispatcher::formatLogEntry)
            .map(logRedactor::redact)
            .filter(Objects::nonNull)
            .toList();

    String safeStackText = logRedactor.redact(stackTrace(ex));

    return new FailResult(
        ex.getClass().getSimpleName() + ": " + ex.getMessage(),
        safeStackText,
        null,
        ex.getClass().getName(),
        frames,
        redactedLogs,
        durationMs);
  }

  private static String formatLogEntry(com.workflowplatform.sdk.worker.context.JobLogEntry e) {
    return String.format("[%s] %-5s %s", e.occurredAt(), e.level(), e.message());
  }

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
    } catch (RuntimeException exception) {
      LOG.error(
          "job_result_report_failed workerId={} jobKey={} topic={}"
              + " resultType={} elapsedMs={}"
              + " deadline={} remainingLockMs={}"
              + " errorType={} errorMessage={} activeJobCount={}",
          workerId,
          jobKey,
          job.getTopicName(),
          result.getClass().getSimpleName(),
          elapsedMillis(reportStartedAtNanos),
          job.getDeadline(),
          remainingLockMillis(job.getDeadline(), Instant.now()),
          exception.getClass().getSimpleName(),
          exception.getMessage(),
          activeJobKeys.size(),
          exception);
    }
  }

  private void reportComplete(long jobKey, CompleteResult result) {
    Map<String, Object> variables = result.getVariables();
    LOG.debug(
        "job_complete_request workerId={} jobKey={} variableCount={} variableNames={}",
        workerId,
        jobKey,
        variableCount(variables),
        variableNames(variables));
    jobStream.reportComplete(jobKey, variables);
  }

  private void reportFail(long jobKey, FailResult result) {
    LOG.debug(
        "job_fail_request workerId={} jobKey={} hasStructured={} logLines={}",
        workerId,
        jobKey,
        result.getStackTrace() != null,
        result.getLogLines() == null ? 0 : result.getLogLines().size());
    jobStream.reportFailFull(jobKey, result);
  }

  private void reportBpmnError(long jobKey, BpmnErrorResult result) {
    LOG.debug(
        "job_bpmn_error_request workerId={} jobKey={} errorCode={} variableCount={}"
            + " variableNames={}",
        workerId,
        jobKey,
        result.getErrorCode(),
        variableCount(result.getVariables()),
        variableNames(result.getVariables()));
    jobStream.reportBpmnError(
        jobKey, result.getErrorCode(), result.getErrorMessage(), result.getVariables());
  }

  private void reportUnknownResult(long jobKey, JobResult result) {
    LOG.error(
        "job_result_unknown workerId={} jobKey={} resultClass={} action=report_fail",
        workerId,
        jobKey,
        result.getClass().getName());
    jobStream.reportFail(
        jobKey, "Unknown JobResult subtype: " + result.getClass().getName(), null, null);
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
