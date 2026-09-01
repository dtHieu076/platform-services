package com.workflowplatform.core.auditlog.application.port.in;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;

/**
 * Inbound Port trung tâm nhận yêu cầu ghi nhận nhật ký kiểm toán từ tất cả các Module trong hệ thống.
 */
public interface AuditLogWriter {
    void write(AppendAuditLogCommand command);
}
