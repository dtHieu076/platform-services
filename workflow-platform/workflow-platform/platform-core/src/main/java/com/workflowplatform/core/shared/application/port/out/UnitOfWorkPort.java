package com.workflowplatform.core.shared.application.port.out;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Technology-neutral boundary for executing one unit of work atomically.
 *
 * <p>This contract intentionally does not expose transaction propagation,
 * isolation levels, framework annotations, or a concrete transaction manager.</p>
 */
public interface UnitOfWorkPort {

    /** Executes work that returns a value inside one unit of work. */
    <T> T execute(Supplier<T> work);

    /** Executes work that does not return a value inside one unit of work. */
    void execute(Runnable work);

    /** Shared null guard for implementations without introducing framework types. */
    static <T> Supplier<T> requireWork(Supplier<T> work) {
        return Objects.requireNonNull(work, "work");
    }

    /** Shared null guard for implementations without introducing framework types. */
    static Runnable requireWork(Runnable work) {
        return Objects.requireNonNull(work, "work");
    }
}
