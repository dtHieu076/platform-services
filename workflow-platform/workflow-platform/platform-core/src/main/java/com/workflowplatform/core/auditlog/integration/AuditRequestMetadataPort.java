package com.workflowplatform.core.auditlog.integration;

public interface AuditRequestMetadataPort {

  Metadata currentMetadata();

  record Metadata(String ipAddress, String userAgent, String requestId) {}
}
