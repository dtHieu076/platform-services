package com.workflowplatform.sdk.transport.retry;

import com.workflowplatform.sdk.api.exception.PlatformAuthException;
import com.workflowplatform.sdk.api.exception.PlatformException;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Chạy supplier với retry policy. Auth exception không bao giờ retry. Jitter random hóa delay. */
public final class RetryExecutor {

  private final RetryPolicy policy;
  private final Predicate<PlatformException> isRetryable;

  public RetryExecutor(RetryPolicy policy, Predicate<PlatformException> isRetryable) {
    this.policy = policy;
    this.isRetryable = isRetryable;
  }

  public <T> T execute(Supplier<T> action) {
    PlatformException lastError = null;
    for (int attempt = 1; attempt <= policy.getMaxAttempts(); attempt++) {
      try {
        return action.get();
      } catch (PlatformAuthException authEx) {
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
    throw lastError != null
        ? lastError
        : new PlatformException(
            "Retry executor exhausted with no error captured",
            new IllegalStateException("unreachable"));
  }

  private void sleepBackoff(int attempt) {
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
          "Interrupted while waiting to retry after " + policy.baseBackoff(attempt + 1), ie);
    }
  }
}
