package com.workflowplatform.core.platform.workflowengine.zeebe.export.interfaces.rest;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.IngestZeebeRecordBatchCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.IngestZeebeRecordBatchUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.view.ZeebeIngestReceiptView;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ZeebeExportIngestController {

  private static final Logger log = LoggerFactory.getLogger(ZeebeExportIngestController.class);

  private static final String SIGNATURE_HEADER = "X-Zeebe-Signature";

  private final IngestZeebeRecordBatchUseCase ingestUseCase;
  private final ZeebeExportQueuePort queuePort;
  private final int highWatermark;
  private final AtomicLong rejected503 = new AtomicLong();

  public ZeebeExportIngestController(
      IngestZeebeRecordBatchUseCase ingestUseCase,
      ZeebeExportQueuePort queuePort,
      @Value("${platform.zeebe-export.ingest.queue-high-watermark:500}") int highWatermark) {

    this.ingestUseCase = Objects.requireNonNull(ingestUseCase, "ingestUseCase");

    this.queuePort = Objects.requireNonNull(queuePort, "queuePort");

    if (highWatermark < 1) {
      throw new IllegalArgumentException("queue-high-watermark must be positive");
    }

    this.highWatermark = highWatermark;
  }

  @PostMapping("/ingest")
  public ResponseEntity<Void> ingest(
      @RequestHeader(name = SIGNATURE_HEADER, required = false) String signature,
      @RequestBody String payload) {

    int queueSizeBefore = queuePort.size();
    int payloadBytes =
        payload == null ? 0 : payload.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;

    if (queueSizeBefore >= highWatermark) {
      long rejected = rejected503.incrementAndGet();

      log.warn(
          "ingest_backpressure_rejected queueSize={}"
              + " watermark={} rejectedTotal={} payloadBytes={}",
          queueSizeBefore,
          highWatermark,
          rejected,
          payloadBytes);

      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }

    long startedAtNanos = System.nanoTime();

    try {
      ZeebeIngestReceiptView receipt =
          ingestUseCase.execute(new IngestZeebeRecordBatchCommand(payload, signature));

      long elapsedMs = (System.nanoTime() - startedAtNanos) / 1_000_000L;

      log.info(
          "ingest_acknowledged httpStatus=200 receipt={}"
              + " queueSizeBefore={} queueSizeAfter={}"
              + " payloadBytes={} elapsedMs={}",
          receipt,
          queueSizeBefore,
          queuePort.size(),
          payloadBytes,
          elapsedMs);

      return ResponseEntity.ok().build();
    } catch (RuntimeException exception) {
      long elapsedMs = (System.nanoTime() - startedAtNanos) / 1_000_000L;

      log.error(
          "ingest_failed queueSize={} payloadBytes={}" + " signaturePresent={} elapsedMs={}",
          queuePort.size(),
          payloadBytes,
          signature != null && !signature.isBlank(),
          elapsedMs,
          exception);

      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }
}
