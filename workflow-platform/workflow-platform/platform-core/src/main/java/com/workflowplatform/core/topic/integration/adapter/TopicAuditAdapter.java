package com.workflowplatform.core.topic.integration.adapter;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.topic.integration.TopicAuditPort;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TopicAuditAdapter implements TopicAuditPort {

  private static final String ACTION = "topic.config.updated";
  private static final String RESOURCE_TYPE = "topic";

  private final AuditLogWriter auditLogWriter;

  @Override
  public void recordConfigUpdated(
      UUID environmentId,
      UUID topicId,
      Map<String, Object> beforeState,
      Map<String, Object> afterState,
      String reason,
      UUID actorId) {

    auditLogWriter.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            ACTION,
            RESOURCE_TYPE,
            topicId.toString(),
            topicId.toString(),
            beforeState,
            afterState,
            reason));
  }
}
