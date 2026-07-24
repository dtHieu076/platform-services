package com.workflowplatform.sdk.api;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

import com.workflowplatform.sdk.api.result.BpmnErrorResult;
import com.workflowplatform.sdk.api.result.CompleteResult;
import com.workflowplatform.sdk.api.result.FailResult;

/**
 * Fluent DSL returned by every {@code @JobHandler} method to describe the
 * outcome of a job (US-057).
 *
 * <p>
 * A JobResult is one of exactly three concrete subtypes, each mapping to
 * a distinct Zeebe command:
 * <table>
 * <tr>
 * <th>Subtype</th>
 * <th>Zeebe command</th>
 * <th>When to use</th>
 * </tr>
 * <tr>
 * <td>{@link CompleteResult}</td>
 * <td>{@code CompleteJobCommand}</td>
 * <td>Job succeeded, process token moves to the next element</td>
 * </tr>
 * <tr>
 * <td>{@link FailResult}</td>
 * <td>{@code FailJobCommand}</td>
 * <td>Technical failure that a retry might resolve
 * (network timeout, transient 5xx, ...)</td>
 * </tr>
 * <tr>
 * <td>{@link BpmnErrorResult}</td>
 * <td>{@code ThrowErrorCommand}</td>
 * <td>Business outcome the BPMN diagram is designed to route via an
 * Error Boundary Event
 * (payment declined, insufficient balance, ...)</td>
 * </tr>
 * </table>
 *
 * <p>
 * <b>Choosing between FailResult and BpmnErrorResult</b> (BR-033):
 * <ul>
 * <li>If retrying <em>could</em> solve the problem → {@code fail()};</li>
 * <li>If retrying <em>cannot</em> solve the problem and the process must
 * branch differently → {@code bpmnError()}.</li>
 * </ul>
 *
 * <p>
 * <b>Handler DSL usage:</b>
 * 
 * <pre>
 *   {@literal @}JobHandler(topic = "payment-process")
 *   public JobResult handle(Job job) {
 *       try {
 *           var out = doPayment(job);
 *           return JobResult.complete(Map.of("paidAt", out.paidAt()));
 *       } catch (CardDeclinedException e) {
 *           return JobResult.bpmnError("PAYMENT_DECLINED", e.getMessage());
 *       } catch (BankTimeoutException e) {
 *           return JobResult.fail("Bank timeout")
 *                   .withRetryBackoff(Duration.ofSeconds(30));
 *       }
 *   }
 * </pre>
 *
 * <p>
 * Instances are immutable and safe to share across threads. All
 * {@code withXxx(...)} methods return a new instance rather than mutating
 * the receiver.
 */
public abstract class JobResult {

    /**
     * Package-visible constructor. External subclasses (typically test
     * mocks) may still extend this class, but standard usage goes through
     * the static factory methods below.
     */
    protected JobResult() {
    }

    // -----------------------------------------------------------------
    // Static factories — the developer-facing DSL
    // -----------------------------------------------------------------

    /** Reports the job as successfully completed with no output variables. */
    public static CompleteResult complete() {
        return new CompleteResult(null);
    }

    /**
     * Reports the job as successfully completed with output variables that
     * will be merged into the process instance.
     *
     * @param variables output variables; null becomes an empty map
     */
    public static CompleteResult complete(Map<String, Object> variables) {
        return new CompleteResult(variables);
    }

    /**
     * Reports a technical failure. The Platform applies the topic's
     * configured retry policy (US-025); if retries are exhausted, an
     * incident is opened automatically.
     *
     * @param errorMessage short human-readable summary; must not be null
     */
    public static FailResult fail(String errorMessage) {
        return new FailResult(errorMessage, null, null);
    }

    /**
     * Reports a technical failure with additional diagnostic detail
     * (typically a stack trace).
     *
     * @param errorMessage short summary; must not be null
     * @param errorDetails long-form diagnostic detail; may be null
     */
    public static FailResult fail(String errorMessage, String errorDetails) {
        return new FailResult(errorMessage, errorDetails, null);
    }

    /**
     * Reports a business-level BPMN error. The Platform forwards it as
     * a Zeebe {@code ThrowErrorCommand}; if the BPMN declares a matching
     * Error Boundary Event, the process token follows the boundary path.
     *
     * <p>
     * The {@code errorCode} MUST match a code declared in the deployed
     * BPMN; the Platform rejects unknown codes (BR-019) to prevent
     * handlers from creating out-of-model flow paths.
     *
     * @param errorCode    BPMN error code (e.g. "PAYMENT_DECLINED"); must
     *                     not be null
     * @param errorMessage human-readable description; may be null
     */
    public static BpmnErrorResult bpmnError(String errorCode, String errorMessage) {
        return new BpmnErrorResult(errorCode, errorMessage, null);
    }

    // -----------------------------------------------------------------
    // Package-visible helper — used by subclasses to freeze incoming maps.
    // Kept here so all three subclasses freeze variable maps identically.
    // -----------------------------------------------------------------

    /**
     * Returns an immutable copy of the given map, or the shared empty map
     * if the input is null.
     *
     * <p>
     * The copy insulates the JobResult from later external mutation of
     * the original map.
     */
    protected static Map<String, Object> freezeVariables(Map<String, Object> variables) {
        if (variables == null || variables.isEmpty()) {
            return Map.of();
        }
        return Map.copyOf(variables);
    }

    /**
     * Validates a required Duration argument. Returns the argument
     * unchanged for chaining.
     *
     * @throws IllegalArgumentException if the duration is negative
     */
    protected static Duration validateBackoff(Duration backoff) {
        if (backoff != null && backoff.isNegative()) {
            throw new IllegalArgumentException("retryBackoff must not be negative, got: " + backoff);
        }
        return backoff;
    }

    /**
     * Convenience wrapper around {@link Objects#requireNonNull(Object, String)}
     * used by all three subclasses.
     */
    protected static <T> T requireNonNull(T value, String name) {
        return Objects.requireNonNull(value, name + " must not be null");
    }
}