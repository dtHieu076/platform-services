package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeDispatchResultResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;

public interface DispatcherPort {

  ZeebeDispatchResultResponse dispatch(ZeebeExportedRecord record);

  default Map<String, ZeebeDispatchResultResponse> dispatchBatch(
      List<ZeebeExportedRecord> records) {
    Map<String, ZeebeDispatchResultResponse> result = new LinkedHashMap<>();
    for (ZeebeExportedRecord r : records) {
      result.put(r.dedupKey(), dispatch(r));
    }
    return result;
  }
}
