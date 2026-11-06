package com.workflowplatform.sdk.worker.stream;

import com.workflowplatform.sdk.api.exception.PlatformException;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.model.JobKey;
import com.workflowplatform.sdk.api.transport.JobStream;
import com.workflowplatform.sdk.api.transport.VariableConverter;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import com.workflowplatform.sdk.worker.lifecycle.ContextPullHandler;
import com.workflowplatform.sdk.worker.lifecycle.SessionStateTracker;
import com.workflowplatform.sdk.worker.resilience.CircuitBreaker;
import com.workflowplatform.sdk.worker.resilience.ReconnectStrategy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Implementation duy nhất của JobStream. Quản lý WS connection: open với headers X-Api-Key +
 * X-Environment, gửi register, wait registered, chạy vòng lặp nhận message. Reconnect qua
 * ReconnectStrategy khi WS đóng.
 */
public final class WebSocketJobStream implements JobStream {

  private static final Logger LOG = LoggerFactory.getLogger(WebSocketJobStream.class);
  private static final Duration SEND_TIMEOUT = Duration.ofSeconds(10);

  private final WorkerConfig config;
  private final String wsUrl;
  private final String apiKey;
  private final String environment;
  private final ReconnectStrategy reconnect;
  private final CircuitBreaker circuit;
  private final VariableConverter variableConverter;
  private final ContextPullHandler contextPullHandler;
  private final SessionStateTracker sessionTracker;

  private final WsMessageSerializer serializer = new WsMessageSerializer();
  private final HttpClient httpClient = HttpClient.newHttpClient();

  // State
  private final AtomicBoolean running = new AtomicBoolean(false); // stream có đang chạy
  private final AtomicReference<WebSocket> currentWs = new AtomicReference<>(); // WS handle
  private final AtomicBoolean registered = new AtomicBoolean(false); // đã nhận "registered" chưa
  private volatile Thread runThread; // thread chạy runLoop()
  private volatile Consumer<Job> onJobReceived; // callback từ dispatcher
  private final Object sendLock = new Object();
  private CompletableFuture<Void> sendChain = CompletableFuture.completedFuture(null);

  public WebSocketJobStream(
      WorkerConfig config,
      String wsUrl,
      String apiKey,
      String environment,
      ReconnectStrategy reconnect,
      CircuitBreaker circuit,
      VariableConverter variableConverter,
      ContextPullHandler contextPullHandler,
      SessionStateTracker sessionTracker) {
    this.config = Objects.requireNonNull(config, "config");
    this.wsUrl = Objects.requireNonNull(wsUrl, "wsUrl");
    this.apiKey = Objects.requireNonNull(apiKey, "apiKey");
    this.environment = Objects.requireNonNull(environment, "environment");
    this.reconnect = Objects.requireNonNull(reconnect, "reconnect");
    this.circuit = Objects.requireNonNull(circuit, "circuit");
    this.variableConverter = Objects.requireNonNull(variableConverter, "variableConverter");
    this.contextPullHandler = Objects.requireNonNull(contextPullHandler, "contextPullHandler");
    this.sessionTracker = Objects.requireNonNull(sessionTracker, "sessionTracker");
  }

  // ============================================================
  // JobStream lifecycle
  // ============================================================

  @Override
  public void start(Consumer<Job> onJobReceived) {
    this.onJobReceived = Objects.requireNonNull(onJobReceived, "onJobReceived");
    if (!running.compareAndSet(false, true)) {
      LOG.debug("ws_stream_start_skipped workerId={} reason=already_running", config.getWorkerId());
      return;
    }
    runThread = new Thread(this::runLoop, "sdk-ws-" + config.getWorkerId());
    runThread.setDaemon(false);
    runThread.start();
    LOG.info(
        "ws_stream_started workerId={} url={} topics={}",
        config.getWorkerId(),
        wsUrl,
        config.getTopics());
  }

  @Override
  public void stop() {
    if (!running.getAndSet(false)) return;
    LOG.info(
        "ws_stream_stop_requested workerId={} registered={}",
        config.getWorkerId(),
        registered.get());

    WebSocket ws = currentWs.get();
    if (ws != null) {
      if (registered.get()) {
        try {
          sendBlocking(ws, WsMessage.Deregister.of("graceful"));
        } catch (RuntimeException ignored) {
          /* best-effort */
        }
      }
      try {
        ws.sendClose(WebSocket.NORMAL_CLOSURE, "client-shutdown");
      } catch (RuntimeException ignored) {
        /* already closed */
      }
    }
  }

  @Override
  public boolean awaitStop(Duration timeout) throws InterruptedException {
    Thread t = runThread;
    if (t == null) return true;
    t.join(timeout.toMillis());
    return !t.isAlive();
  }

  @Override
  public boolean isRunning() {
    return running.get();
  }

  // ============================================================
  // Outbound — multiplexed on the same socket
  // ============================================================

  @Override
  public void reportCapacity(int availableSlots) {
    sendAsync(WsMessage.Capacity.of(availableSlots));
  }

  @Override
  public void reportComplete(long jobKey, Map<String, Object> variables) {
    sendAsync(WsMessage.Complete.of(jobKey, variables));
  }

  @Override
  public void reportFail(
      long jobKey, String errorMessage, String errorDetails, Long retryBackoffMs) {
    sendAsync(WsMessage.Fail.of(jobKey, errorMessage, errorDetails, retryBackoffMs));
  }

  @Override
  public void reportBpmnError(
      long jobKey, String errorCode, String errorMessage, Map<String, Object> variables) {
    sendAsync(WsMessage.BpmnError.of(jobKey, errorCode, errorMessage, variables));
  }

  @Override
  public void reportHeartbeat(List<Long> activeJobKeys) {
    sendAsync(WsMessage.Heartbeat.of(activeJobKeys));
  }

  // ============================================================
  // Connection loop
  // ============================================================

  private void runLoop() {
    LOG.info("ws_loop_entered workerId={}", config.getWorkerId());
    while (running.get()) {
      try {
        circuit.beforeAttempt();
        connectAndProcess();
        reconnect.recordSuccess();
        circuit.recordSuccess();
      } catch (PlatformException pe) {
        reconnect.recordFailure();
        circuit.recordFailure();
        LOG.warn(
            "ws_connection_failed workerId={} error={}", config.getWorkerId(), pe.getMessage());
      } catch (RuntimeException re) {
        reconnect.recordFailure();
        circuit.recordFailure();
        LOG.error("ws_loop_iteration_error workerId={}", config.getWorkerId(), re);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        running.set(false);
        break;
      } finally {
        registered.set(false);
        currentWs.set(null);
        sessionTracker.onDisconnected("iteration-end");
      }
      if (!running.get()) break;
      Duration backoff = reconnect.nextBackoff();
      LOG.info(
          "ws_reconnect_scheduled workerId={} backoffMs={}",
          config.getWorkerId(),
          backoff.toMillis());
      sleepUninterruptibly(backoff);
    }
    LOG.info("ws_loop_exited workerId={}", config.getWorkerId());
  }

  private void connectAndProcess() throws InterruptedException {
    CountDownLatch closed = new CountDownLatch(1);
    Listener listener = new Listener(closed);

    WebSocket ws =
        httpClient
            .newWebSocketBuilder()
            .header("X-Api-Key", apiKey)
            .header("X-Environment", environment)
            .connectTimeout(SEND_TIMEOUT)
            .buildAsync(URI.create(wsUrl), listener)
            .join();

    currentWs.set(ws);
    sessionTracker.onConnected();

    sendBlocking(
        ws,
        WsMessage.Register.of(
            config.getWorkerId(),
            config.getTopics(),
            config.getMaxJobsActive(),
            config.getJobTimeoutMs(),
            config.toMetadata()));
    registered.set(true);
    LOG.info("ws_register_sent workerId={}", config.getWorkerId());

    while (running.get() && closed.getCount() > 0) {
      if (closed.await(500, TimeUnit.MILLISECONDS)) break;
    }

    try {
      ws.sendClose(WebSocket.NORMAL_CLOSURE, "iteration-end");
    } catch (RuntimeException ignored) {
      /* already closed */
    }
  }

  // ============================================================
  // Send helpers
  // ============================================================

  private void sendAsync(Object message) {
    if (message instanceof WsMessage.Heartbeat) {
      sessionTracker.onHeartbeatSent(Instant.now());
    }

    WebSocket ws = currentWs.get();
    if (ws == null || ws.isOutputClosed() || !registered.get()) {
      return;
    }
    String json = serializer.serialize(message);

    synchronized (sendLock) {
      // Chain: đợi send trước xong (thành công hay thất bại đều được),
      // rồi mới gửi message này. Đảm bảo không bao giờ có 2 send đồng thời.
      sendChain =
          sendChain
              .handle((ignored, ex) -> (Void) null)
              .thenCompose(
                  ignored -> {
                    WebSocket liveWs = currentWs.get();
                    if (liveWs == null || liveWs.isOutputClosed() || !registered.get()) {
                      return CompletableFuture.<Void>completedFuture(null);
                    }
                    return liveWs
                        .sendText(json, true)
                        .<Void>thenApply(sent -> null)
                        .exceptionally(
                            e -> {
                              LOG.warn(
                                  "ws_send_failed workerId={} error={}",
                                  config.getWorkerId(),
                                  e.getMessage());
                              return null;
                            });
                  });
    }
  }

  private void sendBlocking(WebSocket ws, Object message) {
    String json = serializer.serialize(message);
    ws.sendText(json, true).orTimeout(SEND_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS).join();
  }

  private static void sleepUninterruptibly(Duration duration) {
    if (duration == null || duration.isZero() || duration.isNegative()) return;
    try {
      Thread.sleep(duration.toMillis());
    } catch (InterruptedException ie) {
      Thread.currentThread().interrupt();
    }
  }

  // ============================================================
  // Incoming listener
  // ============================================================

  private final class Listener implements WebSocket.Listener {
    private final CountDownLatch closed;
    private final StringBuilder buffer = new StringBuilder();

    private Listener(CountDownLatch closed) {
      this.closed = closed;
    }

    @Override
    public void onOpen(WebSocket ws) {
      ws.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
      sessionTracker.onInboundMessage(Instant.now());
      buffer.append(data);
      if (last) {
        String payload = buffer.toString();
        buffer.setLength(0);
        try {
          handleMessage(payload);
        } catch (RuntimeException e) {
          LOG.error("ws_message_handler_error workerId={}", config.getWorkerId(), e);
        }
      }
      ws.request(1);
      return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
      LOG.info("ws_closed workerId={} code={} reason={}", config.getWorkerId(), code, reason);
      closed.countDown();
      return null;
    }

    @Override
    public void onError(WebSocket ws, Throwable error) {
      LOG.warn("ws_error workerId={} error={}", config.getWorkerId(), error.getMessage());
      closed.countDown();
    }
  }

  private void handleMessage(String payload) {
    WsMessage.Incoming incoming = serializer.deserialize(payload);
    switch (incoming) {
      case WsMessage.Registered r -> {
        LOG.info(
            "ws_registered workerId={} sessionId={} granted={} rejected={}",
            config.getWorkerId(),
            r.sessionId(),
            r.grantedTopics(),
            r.rejectedTopics());

        // Báo capacity ban đầu để Core trigger FetchCoordinator.tryFetchFor().
        // Nếu không gửi, WorkerSession.reportedCapacity = 0 → Core không bao giờ
        // gọi ActivateJobs → job nằm chờ vĩnh viễn ở bước đầu tiên của BPMN.
        reportCapacity(config.getMaxJobsActive());
      }
      case WsMessage.Job j -> {
        LOG.debug(
            "ws_job_received workerId={} jobKey={} topic={}",
            config.getWorkerId(),
            j.jobKey(),
            j.topicName());
        onJobReceived.accept(toJob(j));
      }
      case WsMessage.Ping p -> sendAsync(WsMessage.Pong.of());
      case WsMessage.Shutdown s -> {
        LOG.warn(
            "ws_shutdown_received workerId={} reason={} gracePeriodMs={}",
            config.getWorkerId(),
            s.reason(),
            s.gracePeriodMs());
        running.set(false);
      }
      case WsMessage.ReRegisterRequired r -> {
        LOG.warn("ws_reregister_required workerId={} reason={}", config.getWorkerId(), r.reason());
        running.set(false);
      }
      case WsMessage.ContextPullRequest req -> {
        sendAsync(contextPullHandler.handle(req));
      }
    }
  }

  @Override
  public void reportFailFull(long jobKey, com.workflowplatform.sdk.api.result.FailResult result) {
    sendAsync(
        WsMessage.Fail.ofFull(
            jobKey,
            result.getErrorMessage(),
            result.getErrorDetails(),
            result.getRetryBackoff() != null ? result.getRetryBackoff().toMillis() : null,
            result.getThrowableClass(),
            toWsFrames(result.getStackTrace()),
            result.getLogLines(),
            result.getDurationMs()));
  }

  @Override
  public void reportHeartbeatFull(
      List<Long> activeJobKeys,
      Long ackLatencyMs,
      Integer consecutiveMisses,
      String connectionState) {
    sendAsync(
        WsMessage.Heartbeat.ofFull(
            activeJobKeys, ackLatencyMs, consecutiveMisses, connectionState));
  }

  private static List<WsMessage.StackTraceFrame> toWsFrames(
      List<com.workflowplatform.sdk.api.result.FailResult.StackTraceFrame> frames) {
    if (frames == null) return null;
    return frames.stream()
        .map(
            f ->
                new WsMessage.StackTraceFrame(
                    f.className(), f.methodName(), f.fileName(), f.lineNumber()))
        .toList();
  }

  private Job toJob(WsMessage.Job j) {
    String correlationId = null;
    Object cid = j.variables().get("correlationId");
    if (cid != null) correlationId = cid.toString();

    return Job.builder()
        .jobKey(JobKey.of(j.jobKey()))
        .topicName(j.topicName())
        .processInstanceId(j.processInstanceId())
        .processKey(j.processKey())
        .elementId(j.elementId())
        .elementName(j.elementName())
        .elementInstanceKey(j.elementInstanceKey())
        .variables(j.variables())
        .deadline(j.deadline())
        .retryCount(j.retryCount())
        .correlationId(correlationId)
        .converter(variableConverter)
        .build();
  }
}
