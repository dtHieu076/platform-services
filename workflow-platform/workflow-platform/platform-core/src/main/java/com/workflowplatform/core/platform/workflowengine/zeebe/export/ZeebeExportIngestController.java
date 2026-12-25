package com.workflowplatform.core.platform.workflowengine.zeebe.export;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeIngestReceiptResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureGate.BackpressureRejectedException;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.coalesce.CoalescingWalAppender;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.IngestZeebeRecordBatchService;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ZeebeExportIngestController {

  private static final String SIGNATURE_HEADER = "X-Zeebe-Signature";
  private static final long DEFERRED_TIMEOUT_MS = 10_000L;

  private final IngestZeebeRecordBatchService ingestService;

  private final AtomicLong rejected503 = new AtomicLong();

  @PostMapping("/ingest")
  public DeferredResult<ResponseEntity<Void>> ingest(
      @RequestHeader(name = SIGNATURE_HEADER, required = false) String signature,
      @RequestBody String payload) {
    log.debug("ingest_payload={}", payload);

    long receivedAtNanos = System.nanoTime();

    // M1 — cửa nhận hàng
    log.info(
        "ingest_received sizeBytes={} sigPresent={}",
        payload == null ? 0 : payload.length(),
        signature != null && !signature.isBlank());

    DeferredResult<ResponseEntity<Void>> deferred = new DeferredResult<>(DEFERRED_TIMEOUT_MS);

    CompletableFuture<ZeebeIngestReceiptResponse> future;
    try {
      future = ingestService.ingestAsync(new IngestZeebeRecordBatchRequest(payload, signature));
    } catch (RuntimeException e) {
      deferred.setResult(mapExceptionToResponse(e));
      return deferred;
    }

    future.whenComplete(
        (receipt, error) -> {
          long durationMs = (System.nanoTime() - receivedAtNanos) / 1_000_000L;
          if (error != null) {
            // M11 — kết thúc với lỗi
            log.warn(
                "ingest_completed status=error durationMs={} error={}",
                durationMs,
                error.getMessage());

            deferred.setResult(mapExceptionToResponse(error));
          } else {
            // M11 — kết thúc thành công
            log.info(
                "ingest_completed status=ok durationMs={} accepted={} queued={}",
                durationMs,
                receipt.acceptedCount(),
                receipt.queuedCount());

            deferred.setResult(
                ResponseEntity.ok()
                    .header("X-Ingest-Input-Count", String.valueOf(receipt.acceptedCount()))
                    .header("X-Ingest-Queued-Count", String.valueOf(receipt.queuedCount()))
                    .build());
          }
        });

    deferred.onTimeout(
        () ->
            log.warn(
                "ingest_deferred_timeout elapsedMs={} — servlet container sẽ trả 503",
                DEFERRED_TIMEOUT_MS));

    return deferred;
  }

  private ResponseEntity<Void> mapExceptionToResponse(Throwable error) {
    Throwable cause = unwrap(error);
    if (cause instanceof BackpressureRejectedException bp) {
      long rejected = rejected503.incrementAndGet();
      log.warn(
          "ingest_backpressure_503 inflight={} max={} requested={} totalRejected={}",
          bp.currentInflight(),
          bp.maxInflight(),
          bp.requested(),
          rejected);
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .header("Retry-After", "1")
          .build();
    }
    if (cause instanceof CoalescingWalAppender.CoalescerQueueFullException) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .header("Retry-After", "1")
          .build();
    }
    log.error("ingest_failed error={}", cause.getMessage(), cause);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
  }

  private Throwable unwrap(Throwable t) {
    Throwable c = t;
    while (c != null
        && c.getCause() != null
        && (c instanceof CompletionException || c instanceof ExecutionException)) {
      c = c.getCause();
    }
    return c;
  }
}
