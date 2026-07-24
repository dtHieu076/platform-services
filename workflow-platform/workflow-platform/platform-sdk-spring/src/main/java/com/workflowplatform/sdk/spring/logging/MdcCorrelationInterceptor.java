package com.workflowplatform.sdk.spring.logging;

import com.workflowplatform.sdk.api.CorrelationContext;

import org.slf4j.MDC;

/**
 * Bridge from {@link CorrelationContext} (framework-free, in {@code api/})
 * to SLF4J's {@link MDC} so log pattern layouts can render the current
 * correlation id under {@link CorrelationContext#MDC_KEY} (US-069, US-070).
 *
 * <p>
 * The bridge is deliberately a lightweight utility: {@code api/}
 * cannot depend on SLF4J (Vòng 1 zero-framework rule), so this class
 * is the single point where the two worlds meet.
 *
 * <p>
 * <b>Usage inside the SDK.</b> The {@code JobDispatcher} (Vòng 6
 * Phần 2) calls {@link #enter()} right after opening the correlation
 * scope for a job, and {@link #exit()} in the matching {@code finally}
 * block. This keeps the MDC entry in perfect sync with the
 * ThreadLocal-backed correlation context.
 *
 * <p>
 * <b>Usage from application code.</b> Application code rarely needs
 * to call this class directly — a {@code %X{sdk.correlationId}} token
 * in the Logback pattern automatically renders whatever the SDK has
 * bound. Advanced consumers (e.g. a custom Servlet filter that wants
 * to reuse the same MDC key) may call {@link #enter()} / {@link #exit()}
 * around their own scopes.
 *
 * <p>
 * Registered as a Spring bean by
 * {@code PlatformAutoConfiguration} so consumers can override with
 * {@code @ConditionalOnMissingBean}; the utility methods themselves
 * are {@code static} and safe to call whether the bean exists or not.
 */
public final class MdcCorrelationInterceptor {

    private MdcCorrelationInterceptor() {
        // Utility — instantiated only so Spring can hold a bean of this
        // type for override/replace semantics.
    }

    /**
     * Bean-factory hook used by {@code PlatformAutoConfiguration}.
     * Returning a fresh instance avoids leaking state between test
     * contexts.
     */
    public static MdcCorrelationInterceptor create() {
        return new MdcCorrelationInterceptor();
    }

    // -----------------------------------------------------------------
    // Enter / Exit
    // -----------------------------------------------------------------

    /**
     * Copies the current {@link CorrelationContext} value (if any) into
     * MDC under {@link CorrelationContext#MDC_KEY}. Idempotent — safe
     * to call more than once, will simply overwrite with the current
     * value.
     */
    public static void enter() {
        String cid = CorrelationContext.current();
        if (cid != null) {
            MDC.put(CorrelationContext.MDC_KEY, cid);
        } else {
            MDC.remove(CorrelationContext.MDC_KEY);
        }
    }

    /**
     * Removes the MDC entry. Call from a {@code finally} block that
     * matches every {@link #enter()}.
     */
    public static void exit() {
        MDC.remove(CorrelationContext.MDC_KEY);
    }
}