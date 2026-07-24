package com.workflowplatform.sdk.api.result;

import java.time.Duration;
import java.util.Objects;

import com.workflowplatform.sdk.api.JobResult;

/**
 * A {@link JobResult} indicating a technical failure that the Platform
 * should treat as retryable (US-046, US-057).
 *
 * <p>
 * On receipt, the Platform:
 * <ol>
 * <li>calls Zeebe {@code FailJobCommand} with the topic's configured
 * {@code retries} counter decremented by one;</li>
 * <li>if {@link #getRetryBackoff()} is set, passes it to Zeebe as the
 * native {@code retryBackOff} (Zeebe 8.1+); the engine schedules
 * the next retry after that duration;</li>
 * <li>if retries reach zero, Zeebe automatically opens an incident
 * with {@code errorType = JOB_NO_RETRIES}, which the SDK will
 * surface via the Incident APIs.</li>
 * </ol>
 *
 * <p>
 * <b>When NOT to use FailResult:</b>
 * <ul>
 * <li>For expected business outcomes (declined payment, rejected KYC,
 * ...) use {@link BpmnErrorResult} instead — a failure would create
 * a noisy technical incident that operators cannot actually resolve.</li>
 * <li>For missing/invalid input variables, throw the appropriate
 * {@code HandlerMappingException} instead — the framework will
 * fail the job with {@code retries=0} automatically.</li>
 * </ul>
 *
 * <p>
 * Instances are immutable. Prefer the fluent DSL over direct
 * construction:
 * 
 * <pre>
 * return JobResult.fail("Bank API timeout");
 * return JobResult.fail("Bank API timeout", stackTrace)
 *         .withRetryBackoff(Duration.ofSeconds(30));
 * </pre>
 */
public final class FailResult extends JobResult {

    private final String errorMessage;
    private final String errorDetails;
    private final Duration retryBackoff;

    /**
     * Constructs a FailResult.
     *
     * @param errorMessage short summary of the failure; must not be null
     * @param errorDetails long-form diagnostic detail (e.g. stack trace);
     *                     may be null
     * @param retryBackoff how long the engine should wait before the next
     *                     retry; null means use the topic default
     * @throws IllegalArgumentException if retryBackoff is negative
     */
    public FailResult(String errorMessage, String errorDetails, Duration retryBackoff) {
        this.errorMessage = requireNonNull(errorMessage, "errorMessage");
        this.errorDetails = errorDetails;
        this.retryBackoff = validateBackoff(retryBackoff);
    }

    /** Returns the short error summary (never null). */
    public String getErrorMessage() {
        return errorMessage;
    }

    /** Returns the long-form diagnostic detail, or null if not set. */
    public String getErrorDetails() {
        return errorDetails;
    }

    /**
     * Returns the requested retry backoff, or null when the topic's
     * configured default should be used.
     */
    public Duration getRetryBackoff() {
        return retryBackoff;
    }

    /**
     * Returns a new FailResult with the given retry backoff, keeping the
     * current {@code errorMessage} and {@code errorDetails}.
     *
     * @param retryBackoff new backoff; null clears any previously set
     *                     backoff and lets the topic default apply
     * @throws IllegalArgumentException if retryBackoff is negative
     */
    public FailResult withRetryBackoff(Duration retryBackoff) {
        return new FailResult(errorMessage, errorDetails, retryBackoff);
    }

    /**
     * Returns a new FailResult with the given diagnostic detail, keeping
     * the current {@code errorMessage} and {@code retryBackoff}.
     *
     * @param errorDetails new long-form detail; null clears any previously
     *                     set detail
     */
    public FailResult withErrorDetails(String errorDetails) {
        return new FailResult(errorMessage, errorDetails, retryBackoff);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FailResult)) {
            return false;
        }
        FailResult other = (FailResult) o;
        return Objects.equals(errorMessage, other.errorMessage)
                && Objects.equals(errorDetails, other.errorDetails)
                && Objects.equals(retryBackoff, other.retryBackoff);
    }

    @Override
    public int hashCode() {
        return Objects.hash(errorMessage, errorDetails, retryBackoff);
    }

    @Override
    public String toString() {
        return "FailResult[errorMessage=" + errorMessage
                + ", hasDetails=" + (errorDetails != null)
                + ", retryBackoff=" + retryBackoff
                + "]";
    }
}