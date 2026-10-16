package com.workflowplatform.core.platform.workflowengine.zeebe.export;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeIngestReceiptResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureRejectedException;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.IngestZeebeRecordBatchService;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1")
public class ZeebeExportIngestController {

  private static final String SIGNATURE_HEADER = "X-Zeebe-Signature";

  private final IngestZeebeRecordBatchService ingestService;
  private final AtomicLong rejected503 = new AtomicLong();

  public ZeebeExportIngestController(IngestZeebeRecordBatchService ingestService) {
    this.ingestService = Objects.requireNonNull(ingestService, "ingestService");
  }

  @PostMapping("/ingest")
  public ResponseEntity<Void> ingest(
      @RequestHeader(name = SIGNATURE_HEADER, required = false) String signature,
      @RequestBody String payload) {

    try {
      ZeebeIngestReceiptResponse receipt =
          ingestService.ingest(new IngestZeebeRecordBatchRequest(payload, signature));

      return ResponseEntity.ok()
          .header("X-Ingest-Input-Count", String.valueOf(receipt.acceptedCount()))
          .header("X-Ingest-Queued-Count", String.valueOf(receipt.queuedCount()))
          .build();

    } catch (BackpressureRejectedException e) {
      long rejected = rejected503.incrementAndGet();
      log.warn(
          "ingest_backpressure_503 inflight={} max={} requested={} rejectedTotal={}",
          e.currentInflight(),
          e.maxInflight(),
          e.requested(),
          rejected);
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .header("Retry-After", "1")
          .build();
    } catch (RuntimeException e) {
      log.error("ingest_failed error={}", e.getMessage(), e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }
}
