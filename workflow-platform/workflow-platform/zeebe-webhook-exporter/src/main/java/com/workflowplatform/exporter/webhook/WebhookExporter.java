package com.workflowplatform.exporter.webhook;

import io.camunda.zeebe.exporter.api.Exporter;
import io.camunda.zeebe.exporter.api.context.Context;
import io.camunda.zeebe.exporter.api.context.Controller;
import io.camunda.zeebe.protocol.record.Record;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Custom Zeebe Exporter đẩy record về Platform Core qua HTTP webhook.
 *
 * <p>Exporter chỉ commit Zeebe position sau khi Platform Core xác nhận batch bằng HTTP 200.
 *
 * <p>Mỗi record được snapshot thành JSON ngay trong {@link #export(Record)}. Không giữ tham chiếu
 * {@link Record} sau khi phương thức export kết thúc vì đối tượng record thuộc lifecycle của Zeebe
 * Exporter API và không được sử dụng như một immutable snapshot cho xử lý bất đồng bộ.
 */
public class WebhookExporter implements Exporter {

  private static final Logger log = LoggerFactory.getLogger(WebhookExporter.class);

  private static final String HMAC_ALGORITHM = "HmacSHA256";
  private static final String SIGNATURE_HEADER = "X-Zeebe-Signature";

  private static final int BATCH_SIZE = 100;
  private static final long BATCH_TIMEOUT_MS = 50L;
  private static final long RETRY_WAIT_MS = 5_000L;
  private static final long CLOSE_TIMEOUT_MS = 5_000L;
  private static final long HTTP_TIMEOUT_SECONDS = 30L;

  /**
   * Chỉ lưu immutable snapshot của record.
   *
   * <p>Không lưu trực tiếp Record<?> vì payload được gửi ở thời điểm khác với thời điểm Zeebe gọi
   * export().
   */
  private final List<PendingRecord> pendingBatch = new ArrayList<>(BATCH_SIZE);

  private final Object batchLock = new Object();

  private HttpClient httpClient;
  private String backendUrl;
  private String secret;
  private Controller controller;
  private ScheduledExecutorService scheduler;

  private volatile long batchStartTime;
  private volatile boolean closing;

  @Override
  public void configure(Context context) {
    WebhookConfig config = context.getConfiguration().instantiate(WebhookConfig.class);

    this.backendUrl = config.getUrl();
    this.secret = config.getSecret();

    if (backendUrl == null || backendUrl.isBlank()) {
      throw new IllegalArgumentException("WebhookExporter: url is required");
    }

    if (secret == null || secret.isBlank()) {
      throw new IllegalArgumentException("WebhookExporter: secret is required");
    }

    this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    log.info(
        "webhook_exporter_configured url={} batchSize={} batchTimeoutMs={}"
            + " httpTimeoutSeconds={} signatureHeader={}",
        backendUrl,
        BATCH_SIZE,
        BATCH_TIMEOUT_MS,
        HTTP_TIMEOUT_SECONDS,
        SIGNATURE_HEADER);
  }

  @Override
  public void open(Controller controller) {
    this.controller = controller;
    this.closing = false;

    this.scheduler =
        Executors.newSingleThreadScheduledExecutor(
            runnable -> {
              Thread thread = new Thread(runnable, "zeebe-webhook-flusher");
              thread.setDaemon(true);
              return thread;
            });

    scheduler.scheduleAtFixedRate(
        this::flushIfTimeout, BATCH_TIMEOUT_MS, BATCH_TIMEOUT_MS, TimeUnit.MILLISECONDS);

    log.info("webhook_exporter_opened");
  }

  @Override
  public void export(Record<?> record) {
    if (record == null) {
      log.warn("webhook_record_skipped reason=null_record");
      return;
    }

    /*
     * Bắt buộc snapshot dữ liệu ngay trong export().
     *
     * Không đưa Record<?> vào pendingBatch rồi gọi toJson() sau, vì khi batch được flush,
     * tham chiếu record có thể không còn đại diện cho dữ liệu tại thời điểm export() được gọi.
     */
    PendingRecord snapshot =
        new PendingRecord(
            record.toJson(), record.getPosition(), String.valueOf(record.getValueType()));

    synchronized (batchLock) {
      if (pendingBatch.isEmpty()) {
        batchStartTime = System.currentTimeMillis();
      }

      pendingBatch.add(snapshot);

      if (pendingBatch.size() >= BATCH_SIZE) {
        flushBatchBlocking();
      }
    }
  }

  private void flushIfTimeout() {
    synchronized (batchLock) {
      if (!pendingBatch.isEmpty()
          && System.currentTimeMillis() - batchStartTime >= BATCH_TIMEOUT_MS) {
        flushBatchBlocking();
      }
    }
  }

  private void flushBatchBlocking() {
    int attempt = 0;

    while (!Thread.currentThread().isInterrupted() && !closing) {
      attempt++;

      BatchMetadata metadata = currentBatchMetadata();

      try {
        log.debug(
            "webhook_batch_send attempt={} size={} firstPosition={}"
                + " lastPosition={} firstValueType={} lastValueType={}",
            attempt,
            metadata.size(),
            metadata.firstPosition(),
            metadata.lastPosition(),
            metadata.firstValueType(),
            metadata.lastValueType());

        long startedAtNanos = System.nanoTime();

        int statusCode = sendBatchToBackend();

        long elapsedMs = (System.nanoTime() - startedAtNanos) / 1_000_000L;

        controller.updateLastExportedRecordPosition(metadata.lastPosition());

        clearPendingBatch();

        log.info(
            "webhook_batch_acknowledged status={} size={}"
                + " lastPosition={} elapsedMs={} attempts={}",
            statusCode,
            metadata.size(),
            metadata.lastPosition(),
            elapsedMs,
            attempt);

        return;
      } catch (Exception exception) {
        log.warn(
            "webhook_batch_failed attempt={} size={} firstPosition={}"
                + " lastPosition={} retryInMs={} error={}",
            attempt,
            metadata.size(),
            metadata.firstPosition(),
            metadata.lastPosition(),
            RETRY_WAIT_MS,
            exception.getMessage());

        try {
          Thread.sleep(RETRY_WAIT_MS);
        } catch (InterruptedException interruptedException) {
          Thread.currentThread().interrupt();

          log.warn(
              "webhook_batch_retry_interrupted size={} firstPosition={} lastPosition={}",
              metadata.size(),
              metadata.firstPosition(),
              metadata.lastPosition());

          return;
        }
      }
    }
  }

  private int sendBatchToBackend() throws Exception {
    String payload = buildPayload();
    String signature = calculateHmacSha256(payload, secret);

    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(backendUrl))
            .timeout(Duration.ofSeconds(HTTP_TIMEOUT_SECONDS))
            .header("Content-Type", "application/json")
            .header(SIGNATURE_HEADER, signature)
            .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
            .build();

    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

    if (response.statusCode() != 200) {
      throw new IllegalStateException(
          "Platform Core returned HTTP " + response.statusCode() + ": " + response.body());
    }

    return response.statusCode();
  }

  private String buildPayload() {
    StringBuilder payload = new StringBuilder("[");

    for (int index = 0; index < pendingBatch.size(); index++) {
      if (index > 0) {
        payload.append(',');
      }

      payload.append(pendingBatch.get(index).json());
    }

    return payload.append(']').toString();
  }

  private BatchMetadata currentBatchMetadata() {
    if (pendingBatch.isEmpty()) {
      throw new IllegalStateException("Cannot inspect an empty webhook batch");
    }

    PendingRecord first = pendingBatch.get(0);
    PendingRecord last = pendingBatch.get(pendingBatch.size() - 1);

    return new BatchMetadata(
        pendingBatch.size(),
        first.position(),
        last.position(),
        first.valueType(),
        last.valueType());
  }

  private String calculateHmacSha256(String data, String key) throws Exception {
    SecretKeySpec secretKey =
        new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);

    Mac mac = Mac.getInstance(HMAC_ALGORITHM);
    mac.init(secretKey);

    byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

    return HexFormat.of().formatHex(rawHmac);
  }

  private void clearPendingBatch() {
    pendingBatch.clear();
    batchStartTime = 0L;
  }

  @Override
  public void close() {
    closing = true;

    if (scheduler != null) {
      scheduler.shutdown();

      try {
        scheduler.awaitTermination(1, TimeUnit.SECONDS);
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
      }
    }

    synchronized (batchLock) {
      if (!pendingBatch.isEmpty()) {
        flushPendingBatchBeforeClose();
      }
    }

    log.info("webhook_exporter_closed");
  }

  private void flushPendingBatchBeforeClose() {
    long deadline = System.currentTimeMillis() + CLOSE_TIMEOUT_MS;

    while (System.currentTimeMillis() < deadline) {
      BatchMetadata metadata = currentBatchMetadata();

      try {
        int statusCode = sendBatchToBackend();

        controller.updateLastExportedRecordPosition(metadata.lastPosition());

        clearPendingBatch();

        log.info(
            "webhook_shutdown_batch_acknowledged status={}" + " size={} lastPosition={}",
            statusCode,
            metadata.size(),
            metadata.lastPosition());

        return;
      } catch (Exception exception) {
        log.warn(
            "webhook_shutdown_batch_failed size={} lastPosition={} error={}",
            metadata.size(),
            metadata.lastPosition(),
            exception.getMessage());

        try {
          Thread.sleep(500L);
        } catch (InterruptedException interruptedException) {
          Thread.currentThread().interrupt();
          break;
        }
      }
    }

    if (!pendingBatch.isEmpty()) {
      BatchMetadata metadata = currentBatchMetadata();

      log.warn(
          "webhook_shutdown_batch_not_acknowledged size={}"
              + " firstPosition={} lastPosition={};"
              + " records will be replayed by Zeebe",
          metadata.size(),
          metadata.firstPosition(),
          metadata.lastPosition());

      clearPendingBatch();
    }
  }

  /**
   * Immutable snapshot của một Zeebe record tại đúng thời điểm export().
   *
   * @param json JSON hoàn chỉnh của record
   * @param position vị trí của record trong Zeebe log
   * @param valueType loại record dùng cho observability
   */
  private record PendingRecord(String json, long position, String valueType) {

    private PendingRecord {
      if (json == null || json.isBlank()) {
        throw new IllegalArgumentException("Pending record JSON must not be blank");
      }

      if (position < 0) {
        throw new IllegalArgumentException("Pending record position must not be negative");
      }

      if (valueType == null || valueType.isBlank()) {
        valueType = "UNKNOWN";
      }
    }
  }

  private record BatchMetadata(
      int size,
      long firstPosition,
      long lastPosition,
      String firstValueType,
      String lastValueType) {}
}
