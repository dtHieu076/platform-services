package com.workflowplatform.core.jobgateway.session;

import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort.StreamListener;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort.StreamRequest;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort.StreamSubscription;
import com.workflowplatform.core.platform.workflowengine.zeebe.config.ZeebeClientConfiguration.ZeebeClientHolder;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Quản lý vòng đời stream job giữa Core và Zeebe.
 *
 * <p>Mỗi topic có 1 {@link TopicStream} — chịu trách nhiệm:
 *
 * <ul>
 *   <li>Mở stream khi có session đầu tiên cần topic (lazy).
 *   <li>Reconnect với exponential backoff + jitter khi stream đóng.
 *   <li>Watchdog: nếu không nhận job trong {@code idleWatchdogMs}, chủ động đóng stream và mở lại
 *       (bắt trường hợp stream silent mà SDK không báo lỗi).
 *   <li>Recreate Zeebe client khi reconnect fail liên tiếp vượt ngưỡng — giải phóng gRPC channel bị
 *       stuck.
 *   <li>Đóng stream khi không còn session nào cần topic.
 * </ul>
 *
 * <p><b>Buffer sizing:</b> {@code maxJobsToActivate} của stream = tổng {@code maxJobsActive} của
 * các session + {@code bufferSlack}. Không được lớn hơn quá nhiều, nếu không job sẽ nằm chờ trong
 * buffer client mà không session nào nhận → trễ lock timeout.
 */
@Component
public class StreamLifecycleManager {

  private static final Logger LOG = LoggerFactory.getLogger(StreamLifecycleManager.class);

  private final JobStreamPort streamPort;
  private final WorkerSessionRegistry registry;
  private final ZeebeClientHolder zeebeClientHolder;
  private final UiRealtimePublisher realtimePublisher;
  private final WorkerMetricsThrottle metricsThrottle;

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
      @Value("${platform.zeebe.stream.open-timeout-ms:10000}") long openTimeoutMs,
      @Value("${platform.zeebe.stream.reconnect-delay-ms:2000}") long reconnectBaseDelayMs,
      @Value("${platform.zeebe.stream.reconnect-max-delay-ms:30000}") long reconnectMaxDelayMs,
      @Value("${platform.zeebe.stream.buffer-slack:16}") int bufferSlack,
      @Value("${platform.zeebe.stream.idle-watchdog-ms:300000}") long idleWatchdogMs,
      @Value("${platform.zeebe.stream.consecutive-failure-threshold:3}")
          int consecutiveFailureThreshold) {

    this.streamPort = Objects.requireNonNull(streamPort, "streamPort");
    this.registry = Objects.requireNonNull(registry, "registry");
    this.zeebeClientHolder = Objects.requireNonNull(zeebeClientHolder, "zeebeClientHolder");
    this.realtimePublisher = Objects.requireNonNull(realtimePublisher, "realtimePublisher");
    this.metricsThrottle = Objects.requireNonNull(metricsThrottle, "metricsThrottle");

    this.openTimeout = Duration.ofMillis(Math.max(1000, openTimeoutMs));
    this.reconnectBaseDelayMs = Math.max(100, reconnectBaseDelayMs);
    this.reconnectMaxDelayMs = Math.max(this.reconnectBaseDelayMs, reconnectMaxDelayMs);
    this.bufferSlack = Math.max(1, bufferSlack);
    this.idleWatchdogMs = Math.max(10_000, idleWatchdogMs);
    this.consecutiveFailureThreshold = Math.max(1, consecutiveFailureThreshold);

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

    // Watchdog quét mỗi 30s — phát hiện stream silent.
    this.scheduler.scheduleWithFixedDelay(this::runWatchdog, 30L, 30L, TimeUnit.SECONDS);

    LOG.info(
        "stream_lifecycle_manager_initialized openTimeoutMs={} reconnectBaseMs={}"
            + " reconnectMaxMs={} bufferSlack={} idleWatchdogMs={} failureThreshold={}",
        this.openTimeout.toMillis(),
        this.reconnectBaseDelayMs,
        this.reconnectMaxDelayMs,
        this.bufferSlack,
        this.idleWatchdogMs,
        this.consecutiveFailureThreshold);
  }

  // =================================================================
  // Public API
  // =================================================================

  /** Đảm bảo mỗi topic trong {@code topics} có stream đang mở (idempotent). */
  public void ensureStreamsFor(java.util.Collection<String> topics) {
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
    java.util.Set<String> active = registry.activeTopics();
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

  // =================================================================
  // Internal
  // =================================================================

  private void ensureStream(String topic) {
    streams.computeIfAbsent(topic, t -> new TopicStream(t).start());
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
              TopicName.of(topic),
              MaxJobs.of(buffer),
              JobTimeout.of(300_000L),
              openTimeout);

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

    private int computeBuffer() {
      int totalMax = registry.totalMaxJobsActive(topic);
      if (totalMax <= 0) {
        // Chưa có session report capacity — dùng slack tối thiểu, stream vẫn mở được.
        totalMax = 1;
      }
      return totalMax + bufferSlack;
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

      Optional<WorkerSession> target = registry.selectForDispatch(topic);
      if (target.isEmpty()) {
        // Không có session nào còn chỗ — job sẽ được Zeebe redeliver sau lock timeout.
        LOG.debug(
            "stream_job_no_slot topic={} jobKey={} — leaving for redelivery",
            topic,
            job.jobKey().value());
        return;
      }

      WorkerSession session = target.get();
      long jobKey = job.jobKey().value();
      String jobTopic = job.topicName() == null ? topic : job.topicName().value();

      if (!session.tryAcceptJob(jobTopic, jobKey)) {
        LOG.debug(
            "stream_job_race_lost topic={} jobKey={} sessionId={}",
            topic,
            jobKey,
            session.getSessionId());
        return;
      }

      try {
        session.send(
            com.workflowplatform.core.jobgateway.dto.WsMessages.Job.of(
                jobKey,
                job.topicName().value(),
                job.processInstanceId() == null ? null : job.processInstanceId().toString(),
                job.processKey(),
                job.elementId(),
                job.elementName(),
                null,
                job.variables(),
                job.deadline(),
                job.retryCount()));

        LOG.info(
            "stream_job_dispatched topic={} jobKey={} sessionId={} workerId={} inFlight={}",
            topic,
            jobKey,
            session.getSessionId(),
            session.getWorkerId(),
            session.getInFlightJobs().get());

        broadcastMetrics(session);

      } catch (RuntimeException ex) {
        // Gửi fail → release slot để job có thể redeliver.
        session.onJobFinished(jobKey);
        LOG.warn(
            "stream_job_send_failed topic={} jobKey={} sessionId={} error={}",
            topic,
            jobKey,
            session.getSessionId(),
            ex.getMessage());

        broadcastMetrics(session);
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
