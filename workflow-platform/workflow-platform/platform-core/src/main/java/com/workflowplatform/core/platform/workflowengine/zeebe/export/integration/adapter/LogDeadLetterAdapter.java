package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DeadLetterPort;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LogDeadLetterAdapter implements DeadLetterPort {

  private static final Logger log = LoggerFactory.getLogger(LogDeadLetterAdapter.class);

  @Override
  public void record(ZeebeExportedRecord record, String reason, Throwable cause) {
    log.warn(
        "Zeebe export dead-letter valueType={} intent={} reason={}",
        record == null ? null : record.valueType(),
        record == null ? null : record.intent(),
        reason,
        cause);
  }

  @Override
  public void recordBatch(List<ZeebeExportedRecord> records, String reason, Throwable cause) {
    if (records == null || records.isEmpty()) return;
    log.warn("Zeebe export dead-letter batch count={} reason={}", records.size(), reason, cause);
  }
}
