package com.workflowplatform.sdk.spring.worker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Central registry of every {@code @JobWorker} method discovered while
 * the Spring context is bootstrapping (US-054).
 *
 * <p>
 * Populated by {@link JobWorkerBeanPostProcessor} as beans are
 * created; consumed by {@link JobWorkerLifecycle} once the context is
 * ready.
 *
 * <p>
 * Enforces the "one handler per topic" contract loudly at
 * registration time — two beans claiming the same topic would silently
 * race to fetch the same jobs, so we fail-fast at startup instead
 * (BR-034).
 */
public final class JobWorkerRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(JobWorkerRegistry.class);

    private final List<JobWorkerMethodMetadata> methods = new ArrayList<>();
    private final Set<String> claimedTopics = new HashSet<>();

    /**
     * Registers a {@code @JobWorker} method. Called from
     * {@link JobWorkerBeanPostProcessor} on every scanned method.
     *
     * @throws IllegalStateException if another handler already claims
     *                               the same topic
     */
    public void register(JobWorkerMethodMetadata metadata) {
        String topic = metadata.getAnnotation().topic();
        if (!claimedTopics.add(topic)) {
            String previous = findPreviousHandlerForTopic(topic);
            throw new IllegalStateException(
                    "Duplicate @JobWorker(topic=\"" + topic + "\"): "
                            + metadata.qualifiedName()
                            + " conflicts with " + previous
                            + ". Each topic must have exactly one handler.");
        }
        methods.add(metadata);
        LOG.info("Registered @JobWorker method {} on topic '{}'",
                metadata.qualifiedName(), topic);
    }

    /** Snapshot of every registered method, in registration order. */
    public List<JobWorkerMethodMetadata> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(methods));
    }

    public int size() {
        return methods.size();
    }

    // -----------------------------------------------------------------
    // Internals
    // -----------------------------------------------------------------

    private String findPreviousHandlerForTopic(String topic) {
        for (JobWorkerMethodMetadata m : methods) {
            if (topic.equals(m.getAnnotation().topic())) {
                return m.qualifiedName();
            }
        }
        return "<unknown>"; // shouldn't happen — the set said we had one
    }
}