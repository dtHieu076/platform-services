package com.workflowplatform.core.platform.workflowengine.zeebe.export.service;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.ProcessZeebeExportedRecordRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeDispatchResultResponse;

public interface ProcessZeebeExportedRecordService {

  ZeebeDispatchResultResponse process(ProcessZeebeExportedRecordRequest request);
}
