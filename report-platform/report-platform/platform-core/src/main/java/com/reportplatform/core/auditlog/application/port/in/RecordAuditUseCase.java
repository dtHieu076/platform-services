package com.reportplatform.core.auditlog.application.port.in;

import com.reportplatform.core.auditlog.application.command.RecordAuditCommand;

/**
 * Use case ghi audit. Được feature khác inject và gọi (fire-and-forget-ish).
 * KHÔNG throw runtime để tránh chặn business flow — impl swallow exception + log.
 */
public interface RecordAuditUseCase {
    void execute(RecordAuditCommand command);
}
