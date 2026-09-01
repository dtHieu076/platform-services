package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.IngestZeebeRecordBatchCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.view.ZeebeIngestReceiptView;

public interface IngestZeebeRecordBatchUseCase {
    ZeebeIngestReceiptView execute(IngestZeebeRecordBatchCommand command);
}
