package com.workflowplatform.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method as a Job handler that will be auto-registered by the
 * SDK when the Spring Boot integration scans the application context
 * (US-054).
 *
 * <p>
 * Example:
 * 
 * <pre>
 *   {@literal @}Component
 *   public class PaymentHandler {
 *
 *       {@literal @}JobWorker(topic = "payment-process")
 *       public JobResult handle(Job job) {
 *           return JobResult.complete();
 *       }
 *   }
 * </pre>
 *
 * <p>
 * <b>Method signature contract:</b>
 * <ul>
 * <li>Return type MUST be {@code JobResult} (or a subclass thereof).</li>
 * <li>Parameters may combine, in any order:
 * <ul>
 * <li>a single {@code Job} parameter — auto-injected;</li>
 * <li>any number of {@code @Variable} parameters — resolved per US-061;</li>
 * <li>at most one {@code @Variables} parameter — resolved per US-062.</li>
 * </ul>
 * </li>
 * <li>The method may throw {@code BpmnErrorException} to signal a
 * business-level BPMN error; any other exception is treated as a
 * technical failure and dispatched via {@code fail()}.</li>
 * </ul>
 *
 * <p>
 * This annotation is intentionally NOT called {@code @JobHandler} to
 * avoid clashing with the {@code JobHandler} functional interface used
 * by the imperative Builder API. See the Vòng 1 kickoff decision.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface JobWorker {

    /**
     * The Zeebe topic (job type) this handler subscribes to. Must
     * exactly match the {@code zeebe:taskDefinition type} declared on
     * the corresponding BPMN Service Task.
     */
    String topic();

    /**
     * Maximum number of jobs of this topic that can be processed
     * concurrently by the worker's thread pool. Corresponds to
     * {@code WorkerConfig.maxJobsActive}.
     */
    int maxJobsActive() default 10;

    /**
     * How long the Platform should lock each activated job, in
     * milliseconds. When the handler runs longer than this, the SDK's
     * heartbeat loop extends the deadline (US-048).
     */
    long jobTimeoutMs() default 300_000L;

    /**
     * Optional stable identifier for the worker. When left blank
     * (default), the SDK generates a UUID-based id at startup.
     */
    String workerId() default "";
}