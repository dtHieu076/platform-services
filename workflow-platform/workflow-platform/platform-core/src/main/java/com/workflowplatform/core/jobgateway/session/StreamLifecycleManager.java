package com.workflowplatform.core.jobgateway.session;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.integration.JobCommandPort;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort.StreamListener;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort.StreamRequest;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort.StreamSubscription;
import com.workflowplatform.core.jobgateway.integration.ProcessInstanceLookupPort;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.platform.workflowengine.zeebe.config.ZeebeClientConfiguration.ZeebeClientHolder;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import com.workflowplatform.core.shared.port.CachePort;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class StreamLifecycleManager {
  private static final Logger LOG = LoggerFactory.getLogger(StreamLifecycleManager.class);
  private static final String WORKER_CACHE_PREFIX = "zeebe:jobw:";
  private static final String FIELD_SEP = "\u001F";
  private static final String JOB_FAILED_EVENT_TYPE = "job.failed";
  private static final String QUEUE_FULL_REASON = "CORE_QUEUE_FULL";
  private static final String WEBHOOK_SCHEMA_VERSION = "1.0";
  private static final long QUEUE_FULL_RETRY_BACKOFF_MS = 1_000L;

  private final CachePort cache;
  private final ServiceRepository serviceRepository;
  private final Function<UUID, String> serviceNameLoader;
  private final Cache<UUID, String> serviceNameCache;
  private final JobStreamPort streamPort;
  private final WorkerSessionRegistry registry;
  private final ZeebeClientHolder zeebeClientHolder;
  private final UiRealtimePublisher realtimePublisher;
  private final WorkerMetricsThrottle metricsThrottle;
  private final PendingJobQueue pendingQueue;
  private final JobCommandPort jobCommandPort;
  private final JobFlowMetrics jobFlowMetrics;
  private final OutboundWebhookPublisher outboundWebhookPublisher;
  private final ProcessInstanceLookupPort processInstances;

  private final Duration openTimeout;
  private final long reconnectBaseDelayMs;
  private final long reconnectMaxDelayMs;
  private final int bufferSlack;
  private final long idleWatchdogMs;
  private final int consecutiveFailureThreshold;
  private final Map<String, TopicStream> streams = new ConcurrentHashMap<>();
  private final ScheduledExecutorService scheduler;

  public StreamLifecycleManager(
      JobStreamPort streamPort,
      WorkerSessionRegistry registry,
      ZeebeClientHolder zeebeClientHolder,
      UiRealtimePublisher realtimePublisher,
      WorkerMetricsThrottle metricsThrottle,
      PendingJobQueue pendingQueue,
      JobCommandPort jobCommandPort,
      JobFlowMetrics jobFlowMetrics,
      OutboundWebhookPublisher outboundWebhookPublisher,
      ProcessInstanceLookupPort processInstances,
      CachePort cache,
      ServiceRepository serviceRepository,
      @Value("${platform.zeebe.stream.open-timeout-ms:10000}") long openTimeoutMs,
      @Value("${platform.zeebe.stream.reconnect-delay-ms:2000}") long reconnectBaseDelayMs,
      @Value("${platform.zeebe.stream.reconnect-max-delay-ms:30000}") long reconnectMaxDelayMs,
      @Value("${platform.zeebe.stream.buffer-slack:2}") int bufferSlack,
      @Value("${platform.zeebe.stream.idle-watchdog-ms:300000}") long idleWatchdogMs,
      @Value("${platform.zeebe.stream.consecutive-failure-threshold:3}")
          int consecutiveFailureThreshold) {
    this.streamPort = Objects.requireNonNull(streamPort, "streamPort");
    this.registry = Objects.requireNonNull(registry, "registry");
    this.zeebeClientHolder = Objects.requireNonNull(zeebeClientHolder, "zeebeClientHolder");
    this.realtimePublisher = Objects.requireNonNull(realtimePublisher, "realtimePublisher");
    this.metricsThrottle = Objects.requireNonNull(metricsThrottle, "metricsThrottle");
    this.pendingQueue = Objects.requireNonNull(pendingQueue, "pendingQueue");
    this.jobCommandPort = Objects.requireNonNull(jobCommandPort, "jobCommandPort");
    this.jobFlowMetrics = Objects.requireNonNull(jobFlowMetrics, "jobFlowMetrics");
    this.outboundWebhookPublisher =
        Objects.requireNonNull(outboundWebhookPublisher, "outboundWebhookPublisher");
    this.processInstances = Objects.requireNonNull(processInstances, "processInstances");
    this.cache = Objects.requireNonNull(cache, "cache");
    this.serviceRepository = Objects.requireNonNull(serviceRepository, "serviceRepository");
    this.openTimeout = Duration.ofMillis(Math.max(1_000L, openTimeoutMs));
    this.reconnectBaseDelayMs = Math.max(100L, reconnectBaseDelayMs);
    this.reconnectMaxDelayMs = Math.max(this.reconnectBaseDelayMs, reconnectMaxDelayMs);
    this.bufferSlack = Math.max(1, bufferSlack);
    this.idleWatchdogMs = Math.max(10_000L, idleWatchdogMs);
    this.consecutiveFailureThreshold = Math.max(1, consecutiveFailureThreshold);
    this.serviceNameLoader =
        serviceId -> {
          if (serviceId == null) {
            return "";
          }
          return serviceRepository.findById(serviceId).map(ServiceEntity::getName).orElse("");
        };
    this.serviceNameCache =
        Caffeine.newBuilder().maximumSize(1_000).expireAfterWrite(Duration.ofMinutes(5)).build();
    this.scheduler =
        Executors.newSingleThreadScheduledExecutor(
            new ThreadFactory() {
              private final AtomicInteger sequence = new AtomicInteger(1);

              @Override
              public Thread newThread(Runnable runnable) {
                Thread thread =
                    new Thread(runnable, "zeebe-stream-scheduler-" + sequence.getAndIncrement());
                thread.setDaemon(true);
                return thread;
              }
            });
    this.scheduler.scheduleWithFixedDelay(this::runWatchdog, 30L, 30L, TimeUnit.SECONDS);
    LOG.info(
        "stream_lifecycle_manager_initialized openTimeoutMs={} reconnectBaseMs={} reconnectMaxMs={}"
            + " bufferSlack={} idleWatchdogMs={} failureThreshold={} pendingQueueCapacity={}",
        this.openTimeout.toMillis(),
        this.reconnectBaseDelayMs,
        this.reconnectMaxDelayMs,
        this.bufferSlack,
        this.idleWatchdogMs,
        this.consecutiveFailureThreshold,
        pendingQueue.totalSize());
  }

  public void ensureStreamsFor(Collection<String> topics) {
    if (topics == null || topics.isEmpty()) {
      return;
    }
    for (String topic : topics) {
      if (topic == null || topic.isBlank()) {
        continue;
      }
      ensureStream(topic.trim());
    }
  }

  public void reapIdleStreams() {
    Set<String> activeTopics = registry.activeTopics();
    for (Map.Entry<String, TopicStream> entry : streams.entrySet()) {
      if (!activeTopics.contains(entry.getKey())) {
        entry.getValue().stop("no-active-session");
      }
    }
  }

  public void onSessionClosed(WorkerSession session) {
    if (session == null) {
      return;
    }
    for (String topic : session.getGrantedTopics()) {
      boolean stillNeeded = registry.hasAnySessionForTopic(topic);
      if (stillNeeded) {
        continue;
      }
      TopicStream stream = streams.get(topic);
      if (stream != null) {
        stream.stop("no-active-session");
      }
    }
  }

  public void forceReconnectAll(String reason) {
    LOG.warn("stream_force_reconnect_all reason={} streamCount={}", reason, streams.size());
    streams.values().forEach(stream -> stream.forceReconnect(reason));
  }

  public void drainPendingQueue(String topic) {
    if (topic == null || topic.isBlank()) {
      return;
    }
    TopicStream stream = streams.get(topic);
    if (stream != null) {
      stream.drainQueue();
    }
  }

  private void ensureStream(String topic) {
    streams.computeIfAbsent(topic, TopicStream::new).start();
  }

  private void runWatchdog() {
    try {
      for (TopicStream stream : streams.values()) {
        stream.checkIdle();
      }
    } catch (RuntimeException exception) {
      LOG.warn("stream_watchdog_failed error={}", exception.getMessage(), exception);
    }
  }

  @PreDestroy
  void shutdown() {
    LOG.info("stream_lifecycle_manager_shutdown streams={}", streams.size());
    scheduler.shutdownNow();
    streams.values().forEach(stream -> stream.stop("shutdown"));
  }

  private final class TopicStream implements StreamListener {
    private final AtomicBoolean drainInProgress = new AtomicBoolean(false);
    private final String topic;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong lastJobAtMs = new AtomicLong(0L);
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private volatile StreamSubscription subscription;
    private volatile int currentBackoffMs;

    TopicStream(String topic) {
      this.topic = Objects.requireNonNull(topic, "topic");
      this.currentBackoffMs = (int) reconnectBaseDelayMs;
    }

    TopicStream start() {
      if (!running.compareAndSet(false, true)) {
        return this;
      }
      LOG.info("topic_stream_starting topic={}", topic);
      open();
      return this;
    }

    void stop(String reason) {
      if (!running.compareAndSet(true, false)) {
        return;
      }
      LOG.info("topic_stream_stopping topic={} reason={}", topic, reason);
      closeSubscription();
      streams.remove(topic, this);
    }

    void forceReconnect(String reason) {
      if (!running.get()) {
        return;
      }
      LOG.info("topic_stream_force_reconnect topic={} reason={}", topic, reason);
      currentBackoffMs = (int) reconnectBaseDelayMs;
      closeSubscription();
    }

    private void open() {
      if (!running.get()) {
        return;
      }
      if (!registry.hasAnySessionForTopic(topic)) {
        LOG.debug("topic_stream_open_skipped topic={} reason=no-active-session", topic);
        stop("no-active-session");
        return;
      }
      int buffer = computeBuffer();
      StreamRequest request =
          new StreamRequest(
              TopicName.of(topic), MaxJobs.of(buffer), JobTimeout.of(300_000L), openTimeout);
      try {
        StreamSubscription newSubscription = streamPort.openStream(request, this);
        subscription = newSubscription;
        lastJobAtMs.set(System.currentTimeMillis());
        consecutiveFailures.set(0);
        currentBackoffMs = (int) reconnectBaseDelayMs;
        LOG.info("topic_stream_opened topic={} buffer={}", topic, buffer);
      } catch (RuntimeException exception) {
        onOpenFailure(exception);
      }
    }

    private int computeBuffer() {
      int totalMax = registry.totalMaxJobsActive(topic);
      if (totalMax <= 0) {
        totalMax = 1;
      }
      int dynamicSlack = Math.max(bufferSlack, totalMax / 10);
      return totalMax + dynamicSlack;
    }

    private void onOpenFailure(Throwable cause) {
      int failures = consecutiveFailures.incrementAndGet();
      LOG.warn(
          "topic_stream_open_failed topic={} consecutiveFailures={} error={}",
          topic,
          failures,
          cause == null ? "unknown" : cause.getMessage());
      if (failures >= consecutiveFailureThreshold) {
        LOG.warn(
            "topic_stream_recreating_client topic={} consecutiveFailures={} threshold={}",
            topic,
            failures,
            consecutiveFailureThreshold);
        try {
          zeebeClientHolder.recreate();
        } catch (RuntimeException exception) {
          LOG.warn("zeebe_client_recreate_failed error={}", exception.getMessage());
        }
        consecutiveFailures.set(0);
      }
      scheduleReconnect();
    }

    private void scheduleReconnect() {
      if (!running.get()) {
        return;
      }
      long delay = withJitter(currentBackoffMs);
      currentBackoffMs = (int) Math.min(reconnectMaxDelayMs, currentBackoffMs * 2L);
      LOG.info("topic_stream_reconnect_scheduled topic={} delayMs={}", topic, delay);
      scheduler.schedule(
          () -> {
            if (running.get()) {
              open();
            }
          },
          delay,
          TimeUnit.MILLISECONDS);
    }

    private long withJitter(long base) {
      double factor = 0.8 + Math.random() * 0.4;
      return Math.max(100L, (long) (base * factor));
    }

    private void closeSubscription() {
      StreamSubscription current = subscription;
      subscription = null;
      if (current == null) {
        return;
      }
      try {
        current.close();
      } catch (RuntimeException exception) {
        LOG.warn("topic_stream_close_failed topic={} error={}", topic, exception.getMessage());
      }
    }

    @Override
    public void onJob(ActivatedJob job) {
      lastJobAtMs.set(System.currentTimeMillis());
      jobFlowMetrics.recordReceived();
      if (tryDispatch(job)) {
        return;
      }
      enqueue(job);
    }

    private boolean tryDispatch(ActivatedJob job) {
      Optional<WorkerSession> target = registry.selectForDispatch(topic);
      if (target.isEmpty()) {
        return false;
      }
      WorkerSession session = target.get();
      long jobKey = job.jobKey().value();
      if (!session.tryAcceptJob(topic, jobKey)) {
        return false;
      }
      try {
        session.send(buildJobMessage(job));
        registry.trackJobDispatch(jobKey, session.getWorkerId());
        cacheWorkerContext(jobKey, session);
        jobFlowMetrics.recordDispatched();
        LOG.info(
            "stream_job_dispatched topic={} jobKey={} sessionId={} workerId={} inFlight={}",
            topic,
            jobKey,
            session.getSessionId(),
            session.getWorkerId(),
            session.getInFlightJobs().get());
        broadcastMetrics(session);
        return true;
      } catch (RuntimeException exception) {
        session.onJobFinished(jobKey);
        LOG.warn(
            "stream_job_send_failed topic={} jobKey={} sessionId={} error={}",
            topic,
            jobKey,
            session.getSessionId(),
            exception.getMessage());
        broadcastMetrics(session);
        return false;
      }
    }

    private void enqueue(ActivatedJob job) {
      Instant lockDeadline = job.deadline();
      boolean accepted = pendingQueue.offer(topic, job, lockDeadline);
      if (!accepted) {
        handleQueueFull(job);
        return;
      }
      jobFlowMetrics.recordQueued();
      LOG.debug(
          "job_queued topic={} jobKey={} queueSize={} deadline={}",
          topic,
          job.jobKey().value(),
          pendingQueue.size(topic),
          lockDeadline);
    }

    private void handleQueueFull(ActivatedJob job) {
      jobFlowMetrics.recordQueueRejected();
      try {
        jobCommandPort.fail(
            JobKey.of(job.jobKey().value()),
            QUEUE_FULL_REASON,
            "Pending queue for topic '" + topic + "' is full (capacity reached)",
            RetryBackoff.of(QUEUE_FULL_RETRY_BACKOFF_MS));
        jobFlowMetrics.recordFailedExplicit();
        publishQueueFullFailure(job);
        LOG.warn(
            "pending_queue_full_fail_explicit topic={} jobKey={} queueSize={}",
            topic,
            job.jobKey().value(),
            pendingQueue.size(topic));
      } catch (RuntimeException exception) {
        jobFlowMetrics.recordDropped();
        LOG.error(
            "fail_explicit_failed topic={} jobKey={} error={} — job will be redelivered by Zeebe"
                + " lock timeout",
            topic,
            job.jobKey().value(),
            exception.getMessage());
      }
    }

    private void publishQueueFullFailure(ActivatedJob job) {
      if (job.processInstanceId() == null) {
        return;
      }
      try {
        processInstances
            .findEnvironmentIdByProcessInstanceId(job.processInstanceId())
            .ifPresent(environmentId -> publishQueueFullFailure(environmentId, job));
      } catch (RuntimeException exception) {
        LOG.warn(
            "job_failure_environment_resolution_failed topic={} jobKey={} processInstanceId={}"
                + " error={}",
            topic,
            job.jobKey().value(),
            job.processInstanceId(),
            exception.getMessage());
      }
    }

    private void publishQueueFullFailure(UUID environmentId, ActivatedJob job) {
      Instant occurredAt = Instant.now();
      UUID sourceEventId = createQueueFullSourceEventId(environmentId, job);
      OutboundWebhookMessage message =
          new OutboundWebhookMessage(
              sourceEventId,
              environmentId,
              JOB_FAILED_EVENT_TYPE,
              WEBHOOK_SCHEMA_VERSION,
              resolveAggregateId(job),
              null,
              null,
              resolveCorrelationKey(job),
              buildQueueFullFailureData(job),
              occurredAt);
      try {
        outboundWebhookPublisher.publish(message);
      } catch (RuntimeException exception) {
        LOG.warn(
            "outbound_webhook_publish_failed event={} topic={} jobKey={} processInstanceId={}"
                + " sourceEventId={} error={}",
            JOB_FAILED_EVENT_TYPE,
            topic,
            job.jobKey().value(),
            job.processInstanceId(),
            sourceEventId,
            exception.getMessage());
      }
    }

    private UUID createQueueFullSourceEventId(UUID environmentId, ActivatedJob job) {
      String source =
          "job"
              + "|"
              + environmentId
              + "|"
              + job.jobKey().value()
              + "|"
              + JOB_FAILED_EVENT_TYPE
              + "|"
              + QUEUE_FULL_REASON;
      return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
    }

    private UUID resolveAggregateId(ActivatedJob job) {
      if (job.processInstanceId() != null) {
        return job.processInstanceId();
      }
      return UUID.nameUUIDFromBytes(
          ("zeebe-job" + "|" + job.jobKey().value()).getBytes(StandardCharsets.UTF_8));
    }

    private String resolveCorrelationKey(ActivatedJob job) {
      if (job.processInstanceId() != null) {
        return job.processInstanceId().toString();
      }
      return Long.toString(job.jobKey().value());
    }

    private Map<String, Object> buildQueueFullFailureData(ActivatedJob job) {
      Map<String, Object> data = new LinkedHashMap<>();
      data.put("jobKey", job.jobKey().value());
      data.put("topicName", topic);
      data.put("reason", QUEUE_FULL_REASON);
      data.put("message", "Pending queue for topic '" + topic + "' is full");
      data.put("queueSize", pendingQueue.size(topic));
      data.put("retryBackoffMs", QUEUE_FULL_RETRY_BACKOFF_MS);
      data.put("retryCount", job.retryCount());
      if (job.processInstanceId() != null) {
        data.put("processInstanceId", job.processInstanceId().toString());
      }
      putIfNotNull(data, "processKey", job.processKey());
      putIfNotBlank(data, "elementId", job.elementId());
      putIfNotBlank(data, "elementName", job.elementName());
      putIfNotNull(data, "deadline", job.deadline());
      return Map.copyOf(data);
    }

    private void putIfNotNull(Map<String, Object> target, String key, Object value) {
      if (value != null) {
        target.put(key, value);
      }
    }

    private void putIfNotBlank(Map<String, Object> target, String key, String value) {
      if (value != null && !value.isBlank()) {
        target.put(key, value.trim());
      }
    }

    void drainQueue() {
      if (!drainInProgress.compareAndSet(false, true)) {
        return;
      }
      try {
        int safetyBound = 10_000;
        while (safetyBound-- > 0) {
          Optional<WorkerSession> target = registry.selectForDispatch(topic);
          if (target.isEmpty()) {
            return;
          }
          PendingJobQueue.QueuedJob queued = pendingQueue.poll(topic);
          if (queued == null) {
            return;
          }
          WorkerSession session = target.get();
          ActivatedJob job = queued.job();
          long jobKey = job.jobKey().value();
          if (!session.tryAcceptJob(topic, jobKey)) {
            pendingQueue.offer(topic, job, job.deadline());
            return;
          }
          try {
            session.send(buildJobMessage(job));
            registry.trackJobDispatch(jobKey, session.getWorkerId());
            cacheWorkerContext(jobKey, session);
            jobFlowMetrics.recordDispatched();
            jobFlowMetrics.recordDequeued();
            jobFlowMetrics.recordQueueWait(queued.queuedFor());
            LOG.info(
                "stream_job_dispatched_from_queue topic={} jobKey={} sessionId={} workerId={}"
                    + " queueWaitMs={}",
                topic,
                jobKey,
                session.getSessionId(),
                session.getWorkerId(),
                queued.queuedFor().toMillis());
            broadcastMetrics(session);
          } catch (RuntimeException exception) {
            session.onJobFinished(jobKey);
            pendingQueue.offer(topic, job, job.deadline());
            LOG.warn(
                "drain_send_failed topic={} jobKey={} error={}",
                topic,
                jobKey,
                exception.getMessage());
            return;
          }
        }
      } finally {
        drainInProgress.set(false);
      }
    }

    private com.workflowplatform.core.jobgateway.dto.WsMessages.Job buildJobMessage(
        ActivatedJob job) {
      return com.workflowplatform.core.jobgateway.dto.WsMessages.Job.of(
          job.jobKey().value(),
          job.topicName().value(),
          job.processInstanceId() == null ? null : job.processInstanceId().toString(),
          job.processKey(),
          job.elementId(),
          job.elementName(),
          null,
          job.variables(),
          job.deadline(),
          job.retryCount());
    }

    private void cacheWorkerContext(long jobKey, WorkerSession session) {
      try {
        var principal = session.getPrincipal();
        UUID serviceId = principal == null ? null : principal.serviceId();
        String serviceName =
            serviceId == null ? "" : serviceNameCache.get(serviceId, serviceNameLoader);
        String payload =
            session.getWorkerId()
                + FIELD_SEP
                + (serviceId == null ? "" : serviceId.toString())
                + FIELD_SEP
                + (serviceName == null ? "" : serviceName);
        cache.put(WORKER_CACHE_PREFIX + jobKey, payload, Duration.ofHours(2));
      } catch (RuntimeException exception) {
        LOG.warn(
            "worker_context_cache_write_failed jobKey={} error={}", jobKey, exception.getMessage());
      }
    }

    @Override
    public void onStreamClosed(Throwable cause) {
      if (!running.get()) {
        return;
      }
      LOG.warn(
          "topic_stream_closed topic={} cause={} — scheduling reconnect",
          topic,
          cause == null ? "unknown" : cause.getMessage());
      subscription = null;
      scheduleReconnect();
    }

    void checkIdle() {
      if (!running.get()) {
        return;
      }
      if (!registry.hasAnySessionForTopic(topic)) {
        stop("no-active-session");
        return;
      }
      StreamSubscription current = subscription;
      if (current == null || !current.isActive()) {
        return;
      }
      long idleMs = System.currentTimeMillis() - lastJobAtMs.get();
      if (idleMs < idleWatchdogMs) {
        return;
      }
      LOG.warn(
          "topic_stream_idle_detected topic={} idleMs={} thresholdMs={} — forcing reconnect",
          topic,
          idleMs,
          idleWatchdogMs);
      closeSubscription();
    }

    private void broadcastMetrics(WorkerSession session) {
      try {
        if (!metricsThrottle.tryAcquire(session.getWorkerId())) {
          return;
        }
        var principal = session.getPrincipal();
        if (principal == null) {
          return;
        }
        realtimePublisher.publishWorkerStatus(
            principal.environmentId(),
            session.getWorkerId(),
            principal.serviceId(),
            "online",
            new ArrayList<>(session.getGrantedTopics()),
            Instant.now(),
            session.getInFlightJobs().get(),
            session.getMaxJobsActive(),
            session.inFlightByTopicSnapshot());
      } catch (RuntimeException exception) {
        LOG.warn(
            "broadcast_metrics_failed workerId={} error={}",
            session.getWorkerId(),
            exception.getMessage());
      }
    }
  }
}
