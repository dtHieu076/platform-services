package com.workflowplatform.core.platform.workflowengine.zeebe.export.service;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeIngestReceiptResponse;
import java.util.concurrent.CompletableFuture;

public interface IngestZeebeRecordBatchService {

  ZeebeIngestReceiptResponse ingest(IngestZeebeRecordBatchRequest request);

  CompletableFuture<ZeebeIngestReceiptResponse> ingestAsync(IngestZeebeRecordBatchRequest request);

  /**
   * Internal replay — bypass HMAC verify. Chỉ dùng cho DeadLetterReplayService. Wal sequence gốc
   * được dùng làm marker để đảm bảo replay đúng vị trí.
   */
  void replayInternal(long originalWalSequence, IngestZeebeRecordBatchRequest request);
}
