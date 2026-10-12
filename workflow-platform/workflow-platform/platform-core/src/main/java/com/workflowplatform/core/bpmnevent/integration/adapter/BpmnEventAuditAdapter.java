package com.workflowplatform.core.bpmnevent.integration.adapter;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.bpmnevent.integration.BpmnEventAuditPort;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BpmnEventAuditAdapter implements BpmnEventAuditPort {

  private final AuditLogWriter auditLogWriter;

  @Override
  public void record(
      UUID environmentId,
      String action,
      String resourceType,
      String resourceName,
      Map<String, Object> details) {

    auditLogWriter.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId, action, resourceType, resourceName, resourceName, null, details, null));
  }
}
