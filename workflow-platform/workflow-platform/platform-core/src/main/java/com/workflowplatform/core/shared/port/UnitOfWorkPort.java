package com.workflowplatform.core.shared.port;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Technology-neutral boundary for executing one unit of work atomically.
 *
 * <p>This contract intentionally does not expose transaction propagation,
 * isolation levels, framework annotations, or a concrete transaction manager.
 */
public interface UnitOfWorkPort {

  <T> T execute(Supplier<T> work);

  void execute(Runnable work);

  static <T> Supplier<T> requireWork(Supplier<T> work) {
    return Objects.requireNonNull(work, "work");
  }

  static Runnable requireWork(Runnable work) {
    return Objects.requireNonNull(work, "work");
  }
}
