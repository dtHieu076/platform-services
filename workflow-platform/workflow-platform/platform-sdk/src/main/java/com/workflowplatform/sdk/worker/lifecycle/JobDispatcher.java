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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs a single {@link Job} through its owning {@link JobHandler} and
 * dispatches the resulting outcome to the Platform (US-045, US-046,
 * US-047, US-056).
 *
 * <p>
 * The dispatcher is stateless per invocation but stateful at the
 * worker level — it tracks the set of job keys currently locked by
 * this worker in {@link #getActiveJobKeys()} so that {@link HeartbeatLoop}
 * can ask the Platform to extend their deadlines (US-048).
 *
 * <p>
 * <b>Exception routing (US-056):</b>
 * <ul>
 * <li>{@link BpmnErrorException} → {@code throwBpmnError} — business
 * outcome, no incident;</li>
 * <li>{@link HandlerMappingException} → {@code fail(retries=0)} — the
 * job payload is malformed and retrying will not help;</li>
 * <li>any other {@link RuntimeException} → {@code fail} with the topic's
 * default retry policy — the framework assumes a transient
 * technical failure and defers to the topic's retry configuration;</li>
 * <li>anything raised by the reporting call itself (e.g. HTTP failure
 * while sending {@code complete}) is logged and swallowed — the
 * fetch loop must not stop just because reporting one job hit a
 * glitch; the Platform will re-issue the job after the lock
 * expires.</li>
 * </ul>
 *
 * <p>
 * Thread-safe: instances are shared by every worker thread.
 */
public final class JobDispatcher {

    private static final Logger LOG = LoggerFactory.getLogger(JobDispatcher.class);

    private final String workerId;
    private final JobHandler handler;
    private final JobOperations jobOps;
    private final ThreadPoolManager pool;
    private final Set<Long> activeJobKeys = ConcurrentHashMap.newKeySet();

    public JobDispatcher(String workerId,
            JobHandler handler,
            JobOperations jobOps,
            ThreadPoolManager pool) {
        this.workerId = Objects.requireNonNull(workerId, "workerId must not be null");
        this.handler = Objects.requireNonNull(handler, "handler must not be null");
        this.jobOps = Objects.requireNonNull(jobOps, "jobOps must not be null");
        this.pool = Objects.requireNonNull(pool, "pool must not be null");
    }

    // -----------------------------------------------------------------
    // Section 1: Submission — called by FetchLoop
    // -----------------------------------------------------------------

    /**
     * Submits a job for asynchronous handling. Returns immediately after
     * the task is queued; the actual handler runs on a worker thread.
     */
    public void dispatch(Job job) {
        Objects.requireNonNull(job, "job must not be null");
        long jobKey = job.getJobKey().asLong();
        activeJobKeys.add(jobKey);
        pool.submit(() -> processOne(job));
    }

    // -----------------------------------------------------------------
    // Section 2: Query — used by HeartbeatLoop
    // -----------------------------------------------------------------

    /**
     * Returns a snapshot of the job keys currently being handled by
     * this worker's thread pool. The heartbeat loop passes this set to
     * the Platform so it can extend the corresponding deadlines
     * (US-048).
     */
    public Set<Long> getActiveJobKeys() {
        return Set.copyOf(activeJobKeys);
    }

    // -----------------------------------------------------------------
    // Section 3: Core — the single-job processing loop
    // -----------------------------------------------------------------

    private void processOne(Job job) {
        long jobKey = job.getJobKey().asLong();
        String correlationId = job.getCorrelationId();

        // Bind correlation ID for the entire handler lifetime so every
        // log line and outgoing HTTP call (US-070) picks it up.
        try (var scope = correlationId != null
                ? CorrelationContext.set(correlationId)
                : CorrelationContext.setIfAbsent()) {

            JobResult result = invokeHandler(job);
            reportResult(job, result);

        } finally {
            activeJobKeys.remove(jobKey);
            pool.jobFinished();
        }
    }

    /**
     * Invokes the handler and normalises the outcome into a
     * {@link JobResult}. Never rethrows — every failure path is mapped
     * to an equivalent JobResult so the caller can uniformly report it.
     */
    private JobResult invokeHandler(Job job) {
        long jobKey = job.getJobKey().asLong();
        try {
            JobResult result = handler.handle(job);
            if (result == null) {
                LOG.error("worker={} jobKey={} — handler returned null; treating as fail",
                        workerId, jobKey);
                return JobResult.fail(
                        "Handler returned null. Return an explicit JobResult "
                                + "(complete / fail / bpmnError).");
            }
            return result;

        } catch (BpmnErrorException ex) {
            // Explicit business error — thrown, not returned. Convert to
            // the equivalent BpmnErrorResult (US-056 Scenario 1).
            LOG.info("worker={} jobKey={} — handler threw BpmnErrorException code={}",
                    workerId, jobKey, ex.getErrorCode());
            return JobResult.bpmnError(ex.getErrorCode(), ex.getMessage())
                    .withVariables(ex.getVariables());

        } catch (HandlerMappingException ex) {
            // Missing/malformed variables. Fail with retries=0 so the
            // Platform opens an incident instead of hammering the same
            // broken payload (US-056 Scenario 3).
            LOG.error("worker={} jobKey={} — handler mapping error: {}",
                    workerId, jobKey, ex.getMessage());
            return JobResult.fail(ex.getMessage())
                    .withErrorDetails(stackTrace(ex));

        } catch (RuntimeException ex) {
            // Any other unchecked throwable — treat as a transient
            // technical failure and let the topic's retry policy decide.
            LOG.error("worker={} jobKey={} — handler threw {}", workerId, jobKey,
                    ex.getClass().getSimpleName(), ex);
            return JobResult.fail(
                    ex.getClass().getSimpleName() + ": " + ex.getMessage())
                    .withErrorDetails(stackTrace(ex));
        }
    }

    // -----------------------------------------------------------------
    // Section 4: Reporting — send the result to the Platform
    // -----------------------------------------------------------------

    private void reportResult(Job job, JobResult result) {
        long jobKey = job.getJobKey().asLong();
        try {
            if (result instanceof CompleteResult cr) {
                jobOps.complete(jobKey, CompleteJobRequest.builder()
                        .workerId(workerId)
                        .variables(cr.getVariables())
                        .build());
                LOG.debug("worker={} jobKey={} — reported COMPLETE", workerId, jobKey);

            } else if (result instanceof FailResult fr) {
                Long backoffMs = fr.getRetryBackoff() != null
                        ? fr.getRetryBackoff().toMillis()
                        : null;
                jobOps.fail(jobKey, FailJobRequest.builder()
                        .workerId(workerId)
                        .errorMessage(fr.getErrorMessage())
                        .errorDetails(fr.getErrorDetails())
                        .retryBackoffMs(backoffMs)
                        .build());
                LOG.debug("worker={} jobKey={} — reported FAIL", workerId, jobKey);

            } else if (result instanceof BpmnErrorResult br) {
                jobOps.throwBpmnError(jobKey, ThrowBpmnErrorRequest.builder()
                        .workerId(workerId)
                        .errorCode(br.getErrorCode())
                        .errorMessage(br.getErrorMessage())
                        .variables(br.getVariables())
                        .build());
                LOG.debug("worker={} jobKey={} — reported BPMN_ERROR code={}",
                        workerId, jobKey, br.getErrorCode());

            } else {
                // Defensive: unknown subclass. Fail so the job is not left
                // hanging, and log loudly so a developer notices.
                LOG.error("worker={} jobKey={} — unknown JobResult subtype {}",
                        workerId, jobKey, result.getClass().getName());
                jobOps.fail(jobKey, FailJobRequest.builder()
                        .workerId(workerId)
                        .errorMessage("Unknown JobResult subtype: "
                                + result.getClass().getName())
                        .build());
            }

        } catch (PlatformException ex) {
            // Reporting failed. Swallow — the Platform will re-issue the
            // job after the lock expires. Log ERROR so operators can
            // correlate with idempotency issues (BR-032).
            LOG.error("worker={} jobKey={} — failed to report {} result: {}. "
                    + "Job will be re-issued after lock expiry; handler MUST be idempotent.",
                    workerId, jobKey, result.getClass().getSimpleName(), ex.getMessage(), ex);
        }
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    private static String stackTrace(Throwable t) {
        var sw = new java.io.StringWriter();
        try (var pw = new java.io.PrintWriter(sw)) {
            t.printStackTrace(pw);
        }
        return sw.toString();
    }
}
