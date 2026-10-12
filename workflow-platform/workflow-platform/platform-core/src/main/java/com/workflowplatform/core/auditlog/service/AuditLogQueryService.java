package com.workflowplatform.core.auditlog.service;

import com.workflowplatform.core.auditlog.dto.request.ExportAuditLogsRequest;
import com.workflowplatform.core.auditlog.dto.request.ListAuditLogsRequest;
import com.workflowplatform.core.auditlog.dto.response.AuditLogDetailResponse;
import com.workflowplatform.core.auditlog.dto.response.AuditLogExportResponse;
import com.workflowplatform.core.auditlog.dto.response.AuditLogPageResponse;
import java.util.UUID;

public interface AuditLogQueryService {

  AuditLogPageResponse list(UUID environmentId, ListAuditLogsRequest request);

  AuditLogDetailResponse getDetail(UUID environmentId, UUID auditLogId);

  AuditLogExportResponse export(UUID environmentId, ExportAuditLogsRequest request);
}
