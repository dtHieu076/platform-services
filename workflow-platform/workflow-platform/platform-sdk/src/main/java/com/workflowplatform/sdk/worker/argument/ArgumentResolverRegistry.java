package com.workflowplatform.sdk.worker.argument;

import com.workflowplatform.sdk.api.VariableConverter;

import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Ordered chain of {@link ArgumentResolver}s consulted when the SDK
 * needs to build the argument array for a handler invocation
 * (US-061, US-062).
 *
 * <p>
 * The default chain, in priority order:
 * <ol>
 * <li>{@link VariableResolver} — {@code @Variable} parameters;</li>
 * <li>{@link VariablesResolver} — {@code @Variables} parameters;</li>
 * <li>{@link JobObjectResolver} — bare {@code Job} parameters.</li>
 * </ol>
 *
 * <p>
 * The order is deliberate: annotation-based resolvers come first so
 * a developer who annotates a {@code Job} parameter (unlikely, but
 * possible via copy-paste) sees the annotation-driven behavior instead
 * of a silent auto-inject.
 *
 * <p>
 * Registry instances are immutable after construction; extending the
 * chain requires building a new one.
 */
public final class ArgumentResolverRegistry {

    private final List<ArgumentResolver> resolvers;

    private ArgumentResolverRegistry(List<ArgumentResolver> resolvers) {
        this.resolvers = List.copyOf(resolvers);
    }

    /**
     * Returns the default chain wired against the given converter.
     */
    public static ArgumentResolverRegistry defaultRegistry(VariableConverter converter) {
        Objects.requireNonNull(converter, "converter must not be null");
        List<ArgumentResolver> chain = new ArrayList<>();
        chain.add(new VariableResolver(converter));
        chain.add(new VariablesResolver(converter));
        chain.add(new JobObjectResolver());
        return new ArgumentResolverRegistry(chain);
    }

    /**
     * Returns a registry with the given resolvers, in priority order.
     * Used by tests and by advanced consumers who want to inject
     * custom resolvers.
     */
    public static ArgumentResolverRegistry of(List<ArgumentResolver> resolvers) {
        Objects.requireNonNull(resolvers, "resolvers must not be null");
        return new ArgumentResolverRegistry(resolvers);
    }

    /**
     * Returns the first resolver that supports the given parameter, or
     * {@code null} if none does. A null return at registration time is
     * a signature error the caller should surface loudly.
     */
    public ArgumentResolver findResolver(Parameter parameter) {
        for (ArgumentResolver resolver : resolvers) {
            if (resolver.supports(parameter)) {
                return resolver;
            }
        }
        return null;
    }

    public List<ArgumentResolver> getResolvers() {
        return resolvers;
    }
}