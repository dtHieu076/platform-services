package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.deadletter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LogZeebeExportDeadLetterAdapter implements ZeebeExportDeadLetterPort {
    private static final Logger log = LoggerFactory.getLogger(LogZeebeExportDeadLetterAdapter.class);

    @Override
    public void record(ZeebeExportedRecord record, String reason, Throwable cause) {
        log.warn("Zeebe export record moved to dead-letter. valueType={} intent={} reason={}",
            record == null || record.valueType() == null ? null : record.valueType().value(),
            record == null || record.intent() == null ? null : record.intent().value(),
            reason,
            cause);
    }
}
