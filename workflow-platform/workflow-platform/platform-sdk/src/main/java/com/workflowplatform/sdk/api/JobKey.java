package com.workflowplatform.sdk.api;

import java.util.Objects;

/**
 * Type-safe wrapper for a Zeebe job key.
 *
 * <p>
 * Zeebe generates a globally-unique {@code long} identifier for every
 * activated job (see Zeebe protocol {@code ActivateJobsResponse}). Wrapping
 * it in this class prevents accidental mix-ups with other {@code long}-typed
 * identifiers in the SDK API surface — for example
 * {@code processInstanceKey}, {@code elementInstanceKey},
 * {@code incidentKey} — all of which are unrelated Zeebe keys but share
 * the same primitive type.
 *
 * <p>
 * Instances are immutable and safe to share across threads.
 *
 * <p>
 * Example:
 * 
 * <pre>
 * JobKey key = JobKey.of(1234567890L);
 * client.job().complete(key, CompleteJobRequest.builder().build());
 * </pre>
 */
public final class JobKey {

    /** The raw Zeebe job key. */
    private final long value;

    private JobKey(long value) {
        this.value = value;
    }

    /**
     * Wraps a raw Zeebe job key.
     *
     * @param value must be a positive long (Zeebe never issues zero or negative
     *              keys)
     * @throws IllegalArgumentException if value is not positive
     */
    public static JobKey of(long value) {
        if (value <= 0L) {
            throw new IllegalArgumentException("Job key must be positive, got: " + value);
        }
        return new JobKey(value);
    }

    /** Returns the raw {@code long} value carried by this key. */
    public long asLong() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof JobKey)) {
            return false;
        }
        JobKey other = (JobKey) o;
        return this.value == other.value;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return "JobKey[" + value + "]";
    }
}