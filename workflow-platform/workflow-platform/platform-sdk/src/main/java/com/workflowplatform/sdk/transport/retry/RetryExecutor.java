package com.workflowplatform.sdk.transport.retry;

import com.workflowplatform.sdk.api.exception.PlatformAuthException;
import com.workflowplatform.sdk.api.exception.PlatformException;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Executor that applies a {@link RetryPolicy} around a supplier of type
 * {@code T}. Blocks the calling thread between attempts — appropriate
 * for the SDK's worker-thread model (Vòng 6), NOT for a reactive setup.
 *
 * <p>Retry decision:
 * <ul>
 *   <li>{@link PlatformAuthException} → never retried, rethrown
 *       immediately;</li>
 *   <li>any other {@link PlatformException} → retried while the given
 *       {@code isRetryable} predicate returns true and the attempt
 *       counter stays under {@link RetryPolicy#getMaxAttempts()};</li>
 *   <li>arbitrary {@link RuntimeException} from the supplier → rethrown
 *       as-is (this executor only knows about SDK exceptions).</li>
 * </ul>
 *
 * <p>Between attempts the thread sleeps for
 * {@link RetryPolicy#baseBackoff(int)} multiplied by a jitter factor
 * uniformly distributed in {@code [1 - jitter, 1 + jitter]}. The jitter
 * spreads retries across parallel service instances.
 */
public final class RetryExecutor {  // ← ĐỔI THÀNH public

    private final RetryPolicy policy;
    private final Predicate<PlatformException> isRetryable;

    public RetryExecutor(RetryPolicy policy, Predicate<PlatformException> isRetryable) {  // ← ĐỔI THÀNH public
        this.policy = policy;
        this.isRetryable = isRetryable;
    }

    /**
     * Executes the given supplier under this executor's retry policy.
     *
     * @throws PlatformException the last exception observed, if all
     *         attempts fail
     * @throws PlatformAuthException on the first auth failure, without
     *         retrying
     */
    public <T> T execute(Supplier<T> action) {  // ← ĐỔI THÀNH public
        PlatformException lastError = null;
        for (int attempt = 1; attempt <= policy.getMaxAttempts(); attempt++) {
            try {
                return action.get();
            } catch (PlatformAuthException authEx) {
                // Never retry authentication failures.
                throw authEx;
            } catch (PlatformException ex) {
                lastError = ex;
                boolean lastAttempt = attempt == policy.getMaxAttempts();
                if (lastAttempt || !isRetryable.test(ex)) {
                    throw ex;
                }
                sleepBackoff(attempt);
            }
        }
        // Loop only exits via a return or throw above; this line is
        // unreachable in normal flow but keeps the compiler happy and
        // guards against future refactoring.
        throw lastError != null
                ? lastError
                : new PlatformException("Retry executor exhausted with no error captured",
                        new IllegalStateException("unreachable"));
    }

    private void sleepBackoff(int attempt) {
        // "attempt" here is the failed attempt number (1-indexed).
        // The next attempt will be (attempt + 1), so we wait
        // baseBackoff((attempt + 1)).
        Duration base = policy.baseBackoff(attempt + 1);
        if (base.isZero()) {
            return;
        }

        double jitter = policy.getJitter();
        double factor = 1.0 + jitter * (ThreadLocalRandom.current().nextDouble() * 2.0 - 1.0);
        long sleepMs = Math.max(0L, (long) (base.toMillis() * factor));

        try {
            Thread.sleep(sleepMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new PlatformException(
                    "Interrupted while waiting to retry after "
                            + policy.baseBackoff(attempt + 1),
                    ie);
        }
    }
}