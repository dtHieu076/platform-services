package com.workflowplatform.sdk.api;

/**
 * Business logic that processes a single {@link Job} activated by the
 * Platform (US-053, US-054, US-057).
 *
 * <p>
 * Handlers are usually declared implicitly with the
 * {@code @JobWorker} annotation and registered by the Spring Boot
 * integration, but can also be built explicitly with the imperative
 * {@code JobWorkerBuilder} used when Spring is not on the classpath:
 * 
 * <pre>
 *   // Tier 3 (annotation) — Spring Boot:
 *   {@literal @}JobWorker(topic = "payment-process")
 *   public JobResult handle(Job job) {
 *       return JobResult.complete();
 *   }
 *
 *   // Tier 2 (builder) — plain Java:
 *   client.newJobWorker()
 *         .topic("payment-process")
 *         .handler(job -&gt; JobResult.complete())
 *         .open();
 * </pre>
 *
 * <p>
 * <b>Contract:</b>
 * <ul>
 * <li>Return one of {@link JobResult#complete()},
 * {@link JobResult#fail(String)} or
 * {@link JobResult#bpmnError(String, String)} to signal the
 * outcome. Never return {@code null}.</li>
 * <li>Throwing a {@link com.workflowplatform.sdk.api.exception.BpmnErrorException}
 * is equivalent to returning {@link JobResult#bpmnError(String, String)}
 * — the framework catches it and dispatches automatically
 * (see US-056 Scenario 1).</li>
 * <li>Any other exception thrown from the handler is treated as a
 * technical failure and dispatched via
 * {@link JobResult#fail(String)}. Prefer explicit
 * {@link JobResult} returns for predictable error metadata.</li>
 * <li>Handlers MUST be idempotent (BR-032): the Platform guarantees
 * at-least-once delivery, so a slow or lost complete/fail response
 * may cause the same job to be re-dispatched.</li>
 * <li>Handlers may be invoked concurrently from a pool of worker
 * threads. Any shared state accessed inside the handler must be
 * thread-safe.</li>
 * </ul>
 */
@FunctionalInterface
public interface JobHandler {

    /**
     * Handles the given job and returns the outcome.
     *
     * @param job the activated job; never null
     * @return a non-null {@link JobResult}; use the static factories on
     *         {@link JobResult} rather than allocating subtypes directly
     * @throws com.workflowplatform.sdk.api.exception.BpmnErrorException
     *                                                               to signal a
     *                                                               business-level
     *                                                               BPMN error
     *                                                               (equivalent to
     *                                                               returning
     *                                                               {@link JobResult#bpmnError(String, String)})
     */
    JobResult handle(Job job);
}
