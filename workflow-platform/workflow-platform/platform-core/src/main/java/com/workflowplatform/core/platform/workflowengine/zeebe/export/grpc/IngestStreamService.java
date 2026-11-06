package com.workflowplatform.core.platform.workflowengine.zeebe.export.grpc;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureGate.BackpressureRejectedException;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.IngestZeebeRecordBatchService;
import io.grpc.stub.StreamObserver;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * gRPC streaming ingest — song song với HTTP endpoint.
 *
 * <p>Exporter mở 1 kênh, đẩy liên tục {@link IngestBatch}, nhận {@link IngestReceipt} khi record
 * durable. Không thay thế HTTP — cả hai cùng tồn tại cho tới khi exporter cũ ngừng dùng HTTP.
 */
@GrpcService
public class IngestStreamService extends ZeebeExportIngestGrpc.ZeebeExportIngestImplBase {

  private static final Logger LOG = LoggerFactory.getLogger(IngestStreamService.class);

  private final IngestZeebeRecordBatchService ingestService;
  private final ProtobufMapper mapper;

  public IngestStreamService(IngestZeebeRecordBatchService ingestService, ProtobufMapper mapper) {
    this.ingestService = ingestService;
    this.mapper = mapper;
  }

  @Override
  public StreamObserver<IngestBatch> ingest(StreamObserver<IngestReceipt> responseObserver) {
    LOG.info("grpc_ingest_stream_opened");
    final AtomicLong totalBatches = new AtomicLong();
    final AtomicLong totalRecords = new AtomicLong();

    return new StreamObserver<>() {
      @Override
      public void onNext(IngestBatch batch) {
        long batchSeq = batch.getBatchSeq();
        totalBatches.incrementAndGet();
        totalRecords.addAndGet(batch.getRecordsCount());

        IngestZeebeRecordBatchRequestHolder holder;
        try {
          var request = mapper.toIngestRequest(batch);
          holder = new IngestZeebeRecordBatchRequestHolder(request);
        } catch (RuntimeException e) {
          LOG.warn("grpc_ingest_mapper_failed batchSeq={} error={}", batchSeq, e.getMessage());
          responseObserver.onNext(
              IngestReceipt.newBuilder()
                  .setBatchSeq(batchSeq)
                  .setRejection(RejectionReason.MALFORMED)
                  .setRejectionMessage(String.valueOf(e.getMessage()))
                  .build());
          return;
        }

        ingestService
            .ingestAsync(holder.request())
            .whenComplete(
                (receipt, error) -> {
                  if (error != null) {
                    responseObserver.onNext(
                        IngestReceipt.newBuilder()
                            .setBatchSeq(batchSeq)
                            .setRejection(mapError(error))
                            .setRejectionMessage(String.valueOf(error.getMessage()))
                            .build());
                  } else {
                    responseObserver.onNext(
                        IngestReceipt.newBuilder()
                            .setBatchSeq(batchSeq)
                            .setAcceptedCount(receipt.acceptedCount())
                            .setQueuedCount(receipt.queuedCount())
                            .setRejection(RejectionReason.OK)
                            .build());
                  }
                });
      }

      @Override
      public void onError(Throwable t) {
        LOG.warn(
            "grpc_ingest_stream_error batches={} records={} error={}",
            totalBatches.get(),
            totalRecords.get(),
            t.getMessage());
      }

      @Override
      public void onCompleted() {
        LOG.info(
            "grpc_ingest_stream_completed batches={} records={}",
            totalBatches.get(),
            totalRecords.get());
        responseObserver.onCompleted();
      }
    };
  }

  @Override
  public void ping(PingRequest request, StreamObserver<PingResponse> responseObserver) {
    responseObserver.onNext(
        PingResponse.newBuilder()
            .setServerTimestampMs(Instant.now().toEpochMilli())
            .setServerVersion("phase3b")
            .build());
    responseObserver.onCompleted();
  }

  private RejectionReason mapError(Throwable t) {
    Throwable c = t;
    while (c.getCause() != null && c.getCause() != c) c = c.getCause();
    if (c instanceof BackpressureRejectedException) return RejectionReason.BACKPRESSURE;
    if (c instanceof IllegalArgumentException) return RejectionReason.MALFORMED;
    if (c instanceof SecurityException) return RejectionReason.INVALID_SIGNATURE;
    return RejectionReason.INTERNAL_ERROR;
  }

  /** Holder để tránh lambda capture biến không effectively-final. */
  private record IngestZeebeRecordBatchRequestHolder(
      com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request
              .IngestZeebeRecordBatchRequest
          request) {}
}
