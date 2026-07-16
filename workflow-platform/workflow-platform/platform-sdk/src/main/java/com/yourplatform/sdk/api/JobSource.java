package com.yourplatform.sdk.api;

import java.time.Duration;
import java.util.function.Consumer;

/**
 * Strategy interface for the mechanism by which the SDK receives Jobs
 * from the Workflow Platform (Vòng 8 Lượt 2).
 *
 * <p>
 * The SDK ships with one implementation:
 * <ul>
 * <li>{@code HttpLongPollJobSource} — Zeebe-style long-poll over HTTP
 * (the default; matches every SDK version up to Vòng 8 Lượt 1).</li>
 * </ul>
 *
 * <p>
 * A second implementation, {@code KafkaJobSource}, is reserved for V2
 * once the backend Zeebe Kafka Exporter and per-service publisher are
 * in place. This interface exists now so the wire-up in
 * {@code JobWorkerBuilder} does not need to change again when Kafka
 * mode ships.
 *
 * <p>
 * <b>Lifecycle contract:</b>
 * <ol>
 * <li>Call {@link #start(Consumer)} once, supplying a callback that
 * is invoked exactly once per Job received.</li>
 * <li>The source runs on its own thread(s) — {@code start} returns
 * immediately.</li>
 * <li>Call {@link #stop()} to request an orderly exit.</li>
 * <li>Call {@link #awaitStop(Duration)} to block until the source
 * thread(s) have actually exited.</li>
 * </ol>
 *
 * <p>
 * Implementations MUST be safe to call {@link #stop()} more than once.
 */
public interface JobSource {

    /**
     * Begins delivering Jobs to the given callback. Non-blocking:
     * spawns background threads and returns immediately. Idempotent —
     * a second call while already running is a no-op.
     *
     * @param onJobReceived callback to receive each Job; never null
     */
    void start(Consumer<Job> onJobReceived);

    /**
     * Signals the source to exit at the next cycle boundary. Non-blocking.
     * Idempotent.
     */
    void stop();

    /**
     * Waits up to the given duration for the source thread(s) to exit.
     *
     * @return {@code true} if the source exited within the deadline
     */
    boolean awaitStop(Duration timeout) throws InterruptedException;

    /** Returns whether the source is currently active. */
    boolean isRunning();
}