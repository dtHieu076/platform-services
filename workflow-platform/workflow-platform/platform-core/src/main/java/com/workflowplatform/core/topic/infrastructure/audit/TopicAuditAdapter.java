package com.workflowplatform.core.topic.infrastructure.audit;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.topic.application.port.out.TopicAuditPort;
import com.workflowplatform.core.topic.domain.model.Topic;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class TopicAuditAdapter implements TopicAuditPort {
  private final AuditLogWriter auditLogWriter;

  @Override
  public void recordConfigUpdated(UUID environmentId, Topic before, Topic after, String reason) {
    auditLogWriter.write(
        AppendAuditLogCommand.forCurrentActorAction(
            environmentId,
            "topic.config.updated",
            "topic",
            String.valueOf(after.id().value()),
            after.name().value(),
            snapshot(before),
            snapshot(after),
            reason));
  }

  private Map<String, Object> snapshot(Topic topic) {
    var config = topic.config();
    return Map.of(
        "id", topic.id().value(),
        "name", topic.name().value(),
        "maxRetryCount", config == null ? null : config.maxRetryCount().value(),
        "retryBackoffMillis", config == null ? null : config.retryBackoffMillis().value(),
        "retryTimeoutMillis", config == null ? null : config.retryTimeoutMillis().value());
  }
}
