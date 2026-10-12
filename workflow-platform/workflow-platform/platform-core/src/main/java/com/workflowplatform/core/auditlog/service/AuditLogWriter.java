package com.workflowplatform.core.auditlog.service;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;

/** Inbound Port trung tâm nhận yêu cầu ghi nhật ký kiểm toán từ mọi module. */
public interface AuditLogWriter {

  void write(AppendAuditLogRequest request);
}
