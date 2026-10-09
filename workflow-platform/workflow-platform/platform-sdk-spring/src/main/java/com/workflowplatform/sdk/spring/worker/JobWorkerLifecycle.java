package com.workflowplatform.sdk.spring.worker;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.client.WorkflowPlatformClient;
import com.workflowplatform.sdk.spring.autoconfigure.WorkflowPlatformProperties;
import com.workflowplatform.sdk.worker.JobWorkerBuilder;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

/**
 * Đây là orchestrator. Nó implements SmartLifecycle — interface mà Spring gọi tự động khi context
 * khởi động/tắt.
 */
public final class JobWorkerLifecycle implements SmartLifecycle {

    private static final Logger LOG = LoggerFactory.getLogger(JobWorkerLifecycle.class);

    private static final int PHASE = Integer.MAX_VALUE - 100;

    private final JobWorkerRegistry registry;
    private final WorkflowPlatformClient client;
    private final WorkflowPlatformProperties properties;

    private final List<com.workflowplatform.sdk.worker.JobWorker> runningWorkers = new ArrayList<>();
    private volatile boolean running = false;

    public JobWorkerLifecycle(JobWorkerRegistry registry,
            WorkflowPlatformClient client,
            WorkflowPlatformProperties properties) {
        this.registry = registry;
        this.client = client;
        this.properties = properties;
    }

    // -----------------------------------------------------------------
    // SmartLifecycle: startup
    // -----------------------------------------------------------------

    @Override
    public void start() {
        if (running) {
            return;
        }
        int total = registry.size();
        if (total == 0) {
            LOG.info("No @JobWorker methods discovered — nothing to start.");
            running = true;
            return;
        }
        LOG.info("Starting {} @JobWorker(s)...", total);

        for (JobWorkerMethodMetadata metadata : registry.getAll()) {
            try {
                com.workflowplatform.sdk.worker.JobWorker worker = buildWorker(metadata);
                runningWorkers.add(worker);
            } catch (RuntimeException ex) {
                LOG.error("Failed to start @JobWorker {}", metadata.qualifiedName(), ex);
                stopStartedWorkers();
                throw ex;
            }
        }
        running = true;
        LOG.info("All {} @JobWorker(s) started.", total);
    }

    private com.workflowplatform.sdk.worker.JobWorker buildWorker(JobWorkerMethodMetadata metadata) {
        JobWorker annotation = metadata.getAnnotation();
        JobWorkerBuilder builder = client.newJobWorker()
                .topic(annotation.topic())
                .maxJobsActive(annotation.maxJobsActive())
                .jobTimeoutMs(annotation.jobTimeoutMs())
                .handlerMethod(metadata.getBean(), metadata.getMethod());

        if (!annotation.workerId().isEmpty()) {
            builder.workerId(annotation.workerId());
        }

        // Vòng 8 Lượt 1: forward identity hints from configuration.
        WorkflowPlatformProperties.Worker w = properties.getWorker();
        if (w.getServiceName() != null && !w.getServiceName().isBlank()) {
            builder.serviceName(w.getServiceName());
        }
        if (w.getPodName() != null && !w.getPodName().isBlank()) {
            builder.podName(w.getPodName());
        }
        if (w.getVersion() != null && !w.getVersion().isBlank()) {
            builder.version(w.getVersion());
        }
        if (w.getZone() != null && !w.getZone().isBlank()) {
            builder.zone(w.getZone());
        }

        return builder.open();
    }

    // -----------------------------------------------------------------
    // SmartLifecycle: shutdown
    // -----------------------------------------------------------------

    @Override
    public void stop() {
        stopInternal();
    }

    @Override
    public void stop(Runnable callback) {
        try {
            stopInternal();
        } finally {
            callback.run();
        }
    }

    private void stopInternal() {
        if (!running) {
            return;
        }
        LOG.info("Stopping {} @JobWorker(s)...", runningWorkers.size());
        for (com.workflowplatform.sdk.worker.JobWorker worker : runningWorkers) {
            try {
                worker.close();
            } catch (RuntimeException ex) {
                LOG.warn("Error closing worker (continuing with the rest)", ex);
            }
        }
        runningWorkers.clear();
        running = false;
        LOG.info("All @JobWorker(s) stopped.");
    }

    private void stopStartedWorkers() {
        for (com.workflowplatform.sdk.worker.JobWorker worker : runningWorkers) {
            try {
                worker.close();
            } catch (RuntimeException ex) {
                LOG.warn("Error closing partially-started worker", ex);
            }
        }
        runningWorkers.clear();
    }

    // -----------------------------------------------------------------
    // SmartLifecycle contract
    // -----------------------------------------------------------------

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return PHASE;
    }

    @Override
    public boolean isAutoStartup() {
        return true;
    }
}