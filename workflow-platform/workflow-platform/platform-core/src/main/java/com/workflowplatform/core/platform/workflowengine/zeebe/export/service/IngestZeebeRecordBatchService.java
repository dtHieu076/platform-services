package com.workflowplatform.core.platform.workflowengine.zeebe.export.service;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeIngestReceiptResponse;

public interface IngestZeebeRecordBatchService {

  ZeebeIngestReceiptResponse ingest(IngestZeebeRecordBatchRequest request);
}
