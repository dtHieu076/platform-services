package com.workflowplatform.core.auditlog.application.result;

public record AuditLogExportView(byte[] content, String filename, String contentType) {
}
