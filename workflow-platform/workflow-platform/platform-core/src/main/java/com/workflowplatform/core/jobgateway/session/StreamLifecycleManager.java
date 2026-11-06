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
import com.workflowplatform.core.platform.workflowengine.zeebe.config.ZeebeClientConfiguration.ZeebeClientHolder;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import com.workflowplatform.core.shared.port.CachePort;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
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

/** Quản lý vòng đời stream job giữa Core và Zeebe. */
@Component
public class StreamLifecycleManager {

  private static final Logger LOG = LoggerFactory.getLogger(StreamLifecycleManager.class);
  private static final String WORKER_CACHE_PREFIX = "zeebe:jobw:";
  private static final String FIELD_SEP = "\u001F";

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

  private final Duration openTimeout; // Timeout cho thao tác mở stream
  private final long reconnectBaseDelayMs; // Backoff cơ sở khi reconnect
  private final long reconnectMaxDelayMs; // Backoff tối đa
  private final int bufferSlack; // Số job buffer dư thêm, default = 0 trong application.yml
  private final long idleWatchdogMs; // Ngưỡng coi stream là "silent", default = 5 phút
  private final int consecutiveFailureThreshold; // Số lần fail liên tiếp để recreate Zeebe client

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
    this.cache = Objects.requireNonNull(cache, "cache");
    this.serviceRepository = Objects.requireNonNull(serviceRepository, "serviceRepository");
    this.openTimeout = Duration.ofMillis(Math.max(1000, openTimeoutMs));
    this.reconnectBaseDelayMs = Math.max(100, reconnectBaseDelayMs);
    this.reconnectMaxDelayMs = Math.max(this.reconnectBaseDelayMs, reconnectMaxDelayMs);
    this.bufferSlack = Math.max(1, bufferSlack);
    this.idleWatchdogMs = Math.max(10_000, idleWatchdogMs);
    this.consecutiveFailureThreshold = Math.max(1, consecutiveFailureThreshold);

    this.serviceNameLoader =
        id -> {
          if (id == null) return "";
          return serviceRepository.findById(id).map(ServiceEntity::getName).orElse("");
        };
    this.serviceNameCache =
        Caffeine.newBuilder().maximumSize(1_000).expireAfterWrite(Duration.ofMinutes(5)).build();

    this.scheduler =
        Executors.newSingleThreadScheduledExecutor(
            new ThreadFactory() {
              private final AtomicInteger seq = new AtomicInteger(1);

              @Override
              public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "zeebe-stream-scheduler-" + seq.getAndIncrement());
                t.setDaemon(true);
                return t;
              }
            });

    this.scheduler.scheduleWithFixedDelay(this::runWatchdog, 30L, 30L, TimeUnit.SECONDS);

    LOG.info(
        "stream_lifecycle_manager_initialized openTimeoutMs={} reconnectBaseMs={}"
            + " reconnectMaxMs={} bufferSlack={} idleWatchdogMs={} failureThreshold={}"
            + " pendingQueueCapacity={}",
        this.openTimeout.toMillis(),
        this.reconnectBaseDelayMs,
        this.reconnectMaxDelayMs,
        this.bufferSlack,
        this.idleWatchdogMs,
        this.consecutiveFailureThreshold,
        pendingQueue.totalSize());
  }

  // =================================================================
  // Public API
  // =================================================================

  /** Đảm bảo mỗi topic trong {@code topics} có stream đang mở (idempotent). */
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

  /** Đóng stream cho các topic không còn session nào cần. Gọi sau khi session remove. */
  public void reapIdleStreams() {
    Set<String> active = registry.activeTopics();
    for (Map.Entry<String, TopicStream> entry : streams.entrySet()) {
      if (!active.contains(entry.getKey())) {
        entry.getValue().stop("no-active-session");
      }
    }
  }

  /** Gọi khi 1 session đóng — cleanup stream nếu topic không còn ai dùng. */
  public void onSessionClosed(WorkerSession session) {
    if (session == null) {
      return;
    }
    for (String topic : session.getGrantedTopics()) {
      boolean stillNeeded = registry.hasAnySessionForTopic(topic);
      if (!stillNeeded) {
        TopicStream stream = streams.get(topic);
        if (stream != null) {
          stream.stop("no-active-session");
        }
      }
    }
  }

  /**
   * Force đóng và mở lại tất cả stream. Gọi khi phát hiện Zeebe bị reset state (ví dụ sau khi
   * redeploy process definition do NOT_FOUND), vì các stream cũ có thể vẫn "trông sống" nhưng thực
   * tế broker không còn route job tới nữa.
   */
  public void forceReconnectAll(String reason) {
    LOG.warn("stream_force_reconnect_all reason={} streamCount={}", reason, streams.size());
    streams.values().forEach(s -> s.forceReconnect(reason));
  }

  /**
   * Trigger dispatch job từ pending queue cho topic. Được gọi từ {@code
   * WorkerStreamCoordinator.onJobFinished()} khi có session vừa giải phóng slot, hoặc {@code
   * onCapacity()} khi SDK báo tăng capacity.
   *
   * <p>Thread-safe: {@link TopicStream#drainQueue()} chỉ chạy tuần tự trong mỗi topic stream nhờ
   * flag CAS.
   */
  public void drainPendingQueue(String topic) {
    if (topic == null || topic.isBlank()) {
      return;
    }
    TopicStream stream = streams.get(topic);
    if (stream != null) {
      stream.drainQueue();
    }
  }

  // =================================================================
  // Internal
  // =================================================================

  private void ensureStream(String topic) {
    streams.computeIfAbsent(topic, TopicStream::new).start();
  }

  private void runWatchdog() {
    try {
      for (TopicStream stream : streams.values()) {
        stream.checkIdle();
      }
    } catch (RuntimeException ex) {
      LOG.warn("stream_watchdog_failed error={}", ex.getMessage(), ex);
    }
  }

  @PreDestroy
  void shutdown() {
    LOG.info("stream_lifecycle_manager_shutdown streams={}", streams.size());
    scheduler.shutdownNow();
    streams.values().forEach(s -> s.stop("shutdown"));
  }

  // =================================================================
  // Per-topic stream worker
  // =================================================================

  private final class TopicStream implements StreamListener {
    private final AtomicBoolean drainInProgress = new AtomicBoolean(false);
    private final String topic;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong lastJobAtMs = new AtomicLong(0L);
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private volatile StreamSubscription subscription;
    private volatile int currentBackoffMs;

    TopicStream(String topic) {
      this.topic = topic;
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

      // Reset backoff để reconnect ngay, không chờ exponential từ 2000ms.
      this.currentBackoffMs = (int) reconnectBaseDelayMs;

      // Đóng subscription hiện tại. onStreamClosed() sẽ scheduleReconnect().
      closeSubscription();
    }

    // -------------------------------------------------------------
    // Open / reconnect
    // -------------------------------------------------------------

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
        this.subscription = newSubscription;
        this.lastJobAtMs.set(System.currentTimeMillis());
        this.consecutiveFailures.set(0);
        this.currentBackoffMs = (int) reconnectBaseDelayMs;
        LOG.info("topic_stream_opened topic={} buffer={}", topic, buffer);
      } catch (RuntimeException ex) {
        onOpenFailure(ex);
      }
    }

    /* Tính tổng Buffer (số lượng job tối đa mà Zeebe được phép đẩy về trong một stream).*/
    private int computeBuffer() {
      int totalMax = registry.totalMaxJobsActive(topic);
      if (totalMax <= 0) {
        // Chưa có session report capacity — dùng slack tối thiểu
        totalMax = 1;
      }
      // Slack nhỏ: chỉ đủ bù latency mạng. Phần dư Core xử lý qua PendingJobQueue.
      int dynamicSlack = Math.max(2, totalMax / 10);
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
        } catch (RuntimeException ex) {
          LOG.warn("zeebe_client_recreate_failed error={}", ex.getMessage());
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
      // ±20% jitter — tránh reconnect storm khi broker restart.
      double factor = 0.8 + (Math.random() * 0.4);
      return Math.max(100L, (long) (base * factor));
    }

    private void closeSubscription() {
      StreamSubscription s = this.subscription;
      this.subscription = null;
      if (s != null) {
        try {
          s.close();
        } catch (RuntimeException ex) {
          LOG.warn("topic_stream_close_failed topic={} error={}", topic, ex.getMessage());
        }
      }
    }

    // -------------------------------------------------------------
    // StreamListener
    // -------------------------------------------------------------

    @Override
    public void onJob(ActivatedJob job) {
      lastJobAtMs.set(System.currentTimeMillis());
      jobFlowMetrics.recordReceived();

      // Fast path: thử dispatch ngay
      if (tryDispatch(job)) {
        return;
      }

      // Slow path: đưa vào pending queue hoặc fail explicit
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
        // Race lost — để queue xử lý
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
      } catch (RuntimeException ex) {
        session.onJobFinished(jobKey);
        LOG.warn(
            "stream_job_send_failed topic={} jobKey={} sessionId={} error={}",
            topic,
            jobKey,
            session.getSessionId(),
            ex.getMessage());
        broadcastMetrics(session);
        return false;
      }
    }

    private void enqueue(ActivatedJob job) {
      Instant lockDeadline = job.deadline();
      boolean accepted = pendingQueue.offer(topic, job, lockDeadline);

      if (!accepted) {
        // Queue đầy → backpressure: fail explicit để Zeebe redeliver
        jobFlowMetrics.recordQueueRejected();

        try {
          jobCommandPort.fail(
              JobKey.of(job.jobKey().value()),
              "CORE_QUEUE_FULL",
              "Pending queue for topic '" + topic + "' is full (capacity reached)",
              RetryBackoff.of(1000L));

          jobFlowMetrics.recordFailedExplicit();

          LOG.warn(
              "pending_queue_full_fail_explicit topic={} jobKey={} queueSize={}",
              topic,
              job.jobKey().value(),
              pendingQueue.size(topic));
        } catch (RuntimeException ex) {
          jobFlowMetrics.recordDropped();

          LOG.error(
              "fail_explicit_failed topic={} jobKey={} error={} — job will be redelivered"
                  + " by Zeebe lock timeout",
              topic,
              job.jobKey().value(),
              ex.getMessage());
        }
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

    /**
     * Drain job từ pending queue xuống session có slot.
     *
     * <p>Chỉ chạy tuần tự nhờ {@code drainInProgress} flag — tránh nhiều thread cùng poll queue gây
     * race.
     */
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
            // Race lost — đẩy lại queue và dừng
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
          } catch (RuntimeException ex) {
            session.onJobFinished(jobKey);
            pendingQueue.offer(topic, job, job.deadline());

            LOG.warn(
                "drain_send_failed topic={} jobKey={} error={}", topic, jobKey, ex.getMessage());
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

    /**
     * Cache worker context để export path đọc được khi Zeebe emit JOB record.
     *
     * <p>Lý do dùng cache thay vì sửa trực tiếp RocksDB: export record tới SAU dispatch ~400ms
     * (dispatch 17:28:06.788, ingest 17:28:07.221). Lúc dispatch, JOB state chưa tồn tại trong
     * RocksDB. JobReducer đọc cache mỗi khi reduce record của job đó.
     *
     * <p>Format: {@code workerInstanceId \u001F serviceId \u001F serviceName}. Field rỗng nếu không
     * resolve được. TTL 2h đủ cho retry thông thường.
     */
    private void cacheWorkerContext(long jobKey, WorkerSession session) {
      try {
        var principal = session.getPrincipal();
        UUID serviceId = principal != null ? principal.serviceId() : null;
        String serviceName =
            serviceId != null ? serviceNameCache.get(serviceId, serviceNameLoader) : "";

        String payload =
            session.getWorkerId()
                + FIELD_SEP
                + (serviceId == null ? "" : serviceId.toString())
                + FIELD_SEP
                + (serviceName == null ? "" : serviceName);

        cache.put(WORKER_CACHE_PREFIX + jobKey, payload, Duration.ofHours(2));
      } catch (RuntimeException ex) {
        // Không fail dispatch nếu cache write lỗi — worker vẫn nhận job,
        // chỉ mất worker context trong history
        LOG.warn("worker_context_cache_write_failed jobKey={} error={}", jobKey, ex.getMessage());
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
      this.subscription = null;
      scheduleReconnect();
    }

    // -------------------------------------------------------------
    // Watchdog
    // -------------------------------------------------------------

    void checkIdle() {
      if (!running.get()) {
        return;
      }

      if (!registry.hasAnySessionForTopic(topic)) {
        stop("no-active-session");
        return;
      }

      StreamSubscription s = this.subscription;
      if (s == null || !s.isActive()) {
        // Đang chờ reconnect — không cần watchdog.
        return;
      }

      long idleMs = System.currentTimeMillis() - lastJobAtMs.get();
      if (idleMs >= idleWatchdogMs) {
        LOG.warn(
            "topic_stream_idle_detected topic={} idleMs={} thresholdMs={} — forcing reconnect",
            topic,
            idleMs,
            idleWatchdogMs);
        closeSubscription(); // onStreamClosed sẽ scheduleReconnect
      }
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
            new java.util.ArrayList<>(session.getGrantedTopics()),
            java.time.Instant.now(),
            session.getInFlightJobs().get(),
            session.getMaxJobsActive(),
            session.inFlightByTopicSnapshot());
      } catch (RuntimeException ex) {
        LOG.warn(
            "broadcast_metrics_failed workerId={} error={}",
            session.getWorkerId(),
            ex.getMessage());
      }
    }
  }
}
