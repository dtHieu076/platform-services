package com.workflowplatform.exporter.webhook;

import io.camunda.zeebe.exporter.api.Exporter;
import io.camunda.zeebe.exporter.api.context.Context;
import io.camunda.zeebe.exporter.api.context.Controller;
import io.camunda.zeebe.protocol.record.Record;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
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

/**
 * Custom Zeebe Exporter đẩy record về Backend qua HTTP Webhook.
 *
 * Đặc điểm:
 * - Batching: gom 100 record hoặc 50ms rồi gửi 1 HTTP POST.
 * - Retry: block + sleep 5s khi Backend không phản hồi, giữ nguyên
 *   Raft Log của Zeebe làm buffer bền vững tự nhiên.
 * - Position commit: chỉ gọi updateLastExportedRecordPosition
 *   khi Backend trả 200.
 * - HMAC-SHA256: ký payload để xác thực tại Backend.
 *
 * KHÔNG dùng Jackson: dùng Record.toJson() có sẵn của Zeebe.
 */
public class WebhookExporter implements Exporter {

    private static final Logger log = LoggerFactory.getLogger(WebhookExporter.class);

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int BATCH_SIZE = 100;
    private static final long BATCH_TIMEOUT_MS = 50;
    private static final long RETRY_WAIT_MS = 5000;
    private static final long CLOSE_TIMEOUT_MS = 5000;
    private static final long HTTP_TIMEOUT_SECONDS = 30;

    private final List<Record<?>> pendingBatch = new ArrayList<>(BATCH_SIZE);
    private final Object batchLock = new Object();

    private HttpClient httpClient;
    private String backendUrl;
    private String secret;
    private Controller controller;
    private ScheduledExecutorService scheduler;
    private volatile long batchStartTime = 0;
    private volatile boolean closing = false;

    @Override
    public void configure(Context context) {
        WebhookConfig config = context.getConfiguration()
                .instantiate(WebhookConfig.class);
        this.backendUrl = config.getUrl();
        this.secret = config.getSecret();

        if (backendUrl == null || backendUrl.isBlank()) {
            throw new IllegalArgumentException("WebhookExporter: url is required");
        }
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("WebhookExporter: secret is required");
        }

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        log.info("WebhookExporter configured, url={}", backendUrl);
    }

    @Override
    public void open(Controller controller) {
        this.controller = controller;

        // Scheduled flusher: đảm bảo batch được flush khi Zeebe idle
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "webhook-flusher");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::flushIfTimeout,
                BATCH_TIMEOUT_MS, BATCH_TIMEOUT_MS, TimeUnit.MILLISECONDS);

        log.info("WebhookExporter opened");
    }

    @Override
    public void export(Record<?> record) {
        synchronized (batchLock) {
            if (pendingBatch.isEmpty()) {
                batchStartTime = System.currentTimeMillis();
            }
            pendingBatch.add(record);

            if (pendingBatch.size() >= BATCH_SIZE) {
                flushBatchBlocking();
            }
        }
    }

    /**
     * Gọi định kỳ bởi scheduler để flush batch nếu đã timeout.
     * Xử lý case Zeebe idle: có 30 record trong buffer nhưng không
     * record mới đến để trigger export().
     */
    private void flushIfTimeout() {
        synchronized (batchLock) {
            if (!pendingBatch.isEmpty()
                    && System.currentTimeMillis() - batchStartTime >= BATCH_TIMEOUT_MS) {
                flushBatchBlocking();
            }
        }
    }

    /**
     * Flush batch với retry vô hạn khi Backend down.
     * CHÚ Ý: block hoàn toàn thread hiện tại - đây là design đúng
     * vì Zeebe dùng blocking = backpressure tự nhiên.
     * Raft Log giữ record chưa commit position = buffer bền vững.
     */
    private void flushBatchBlocking() {
        while (!Thread.currentThread().isInterrupted() && !closing) {
            try {
                sendBatchToBackend();
                long lastPosition = pendingBatch.get(pendingBatch.size() - 1).getPosition();
                controller.updateLastExportedRecordPosition(lastPosition);
                pendingBatch.clear();
                return;
            } catch (Exception e) {
                log.warn("Backend unreachable, retry in {}ms: {}",
                        RETRY_WAIT_MS, e.getMessage());
                try {
                    Thread.sleep(RETRY_WAIT_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private void sendBatchToBackend() throws Exception {
        // Dùng Record.toJson() có sẵn của Zeebe - format chuẩn, đầy đủ
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < pendingBatch.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(pendingBatch.get(i).toJson());
        }
        sb.append("]");
        String payload = sb.toString();
        String signature = calculateHmacSha256(payload, secret);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(backendUrl))
                .timeout(Duration.ofSeconds(HTTP_TIMEOUT_SECONDS))
                .header("Content-Type", "application/json")
                .header("X-Signature", signature)
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = httpClient.send(req,
                HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            throw new RuntimeException("Backend HTTP " + resp.statusCode()
                    + ": " + resp.body());
        }
    }

    private String calculateHmacSha256(String data, String key) throws Exception {
        SecretKeySpec secretKey = new SecretKeySpec(
                key.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(secretKey);
        byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(rawHmac);
    }

    @Override
    public void close() {
        closing = true;

        if (scheduler != null) {
            scheduler.shutdown();
            try {
                scheduler.awaitTermination(1, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Cố gắng flush cuối với timeout ngắn - KHÔNG loop vô hạn.
        // Nếu fail, Zeebe sẽ replay khi restart (do chưa commit position).
        synchronized (batchLock) {
            if (!pendingBatch.isEmpty()) {
                long deadline = System.currentTimeMillis() + CLOSE_TIMEOUT_MS;
                while (System.currentTimeMillis() < deadline) {
                    try {
                        sendBatchToBackend();
                        long lastPosition = pendingBatch.get(pendingBatch.size() - 1)
                                .getPosition();
                        controller.updateLastExportedRecordPosition(lastPosition);
                        pendingBatch.clear();
                        break;
                    } catch (Exception e) {
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
                if (!pendingBatch.isEmpty()) {
                    log.warn("Không flush được khi shutdown, {} records sẽ replay",
                            pendingBatch.size());
                    pendingBatch.clear();
                }
            }
        }

        log.info("WebhookExporter closed");
    }
}
