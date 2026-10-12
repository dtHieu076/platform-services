package com.workflowplatform.core.auditlog.dto.response;

public record AuditLogExportResponse(byte[] content, String filename, String contentType) {

  public AuditLogExportResponse {
    content = content == null ? new byte[0] : content.clone();
  }

  @Override
  public byte[] content() {
    return content.clone();
  }
}
