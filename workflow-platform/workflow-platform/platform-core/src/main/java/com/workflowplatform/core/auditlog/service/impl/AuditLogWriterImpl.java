package com.workflowplatform.core.auditlog.service.impl;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.entity.AuditLogEntity;
import com.workflowplatform.core.auditlog.entity.enums.AuditActorType;
import com.workflowplatform.core.auditlog.integration.AuditRequestMetadataPort;
import com.workflowplatform.core.auditlog.mapper.AuditSnapshotSanitizer;
import com.workflowplatform.core.auditlog.repository.AuditLogRepository;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AuditLogWriterImpl implements AuditLogWriter {

  private final AuditLogRepository repo;
  private final ActorContextPort actorContext;
  private final AuditRequestMetadataPort requestMetadata;
  private final ClockPort clock;

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void write(AppendAuditLogRequest request) {
    if (request == null) {
      return;
    }

    Instant now = clock.now();

    // 1. Enrich metadata từ HTTP context nếu chưa có
    String effectiveIp = request.ipAddress();
    String effectiveUserAgent = request.userAgent();
    String effectiveRequestId = request.requestId();

    var metadata = requestMetadata.currentMetadata();
    if (metadata != null) {
      if (effectiveIp == null || effectiveIp.isBlank()) {
        effectiveIp = metadata.ipAddress();
      }
      if (effectiveUserAgent == null || effectiveUserAgent.isBlank()) {
        effectiveUserAgent = metadata.userAgent();
      }
      if (effectiveRequestId == null || effectiveRequestId.isBlank()) {
        effectiveRequestId = metadata.requestId();
      }
    }

    // 2. Resolve actor
    AuditActorType actorType;
    UUID actorUserId = null;
    UUID actorServiceId = null;

    if (request.actorType() != null && !request.actorType().isBlank()) {
      actorType = AuditActorType.from(request.actorType());
      actorUserId = request.actorUserId();
      actorServiceId = request.actorServiceId();
    } else {
      ActorPrincipal actor = actorContext.findCurrentActor().orElse(null);
      if (actor == null) {
        actorType = AuditActorType.SYSTEM;
      } else if (actor.isUser()) {
        actorType = AuditActorType.USER;
        actorUserId = actor.id();
      } else if (actor.isService()) {
        actorType = AuditActorType.SERVICE;
        actorServiceId = actor.id();
      } else {
        actorType = AuditActorType.SYSTEM;
      }
    }

    // 3. Sanitize before/after state
    String beforeJson = AuditSnapshotSanitizer.sanitizeToJson(request.beforeState());
    String afterJson = AuditSnapshotSanitizer.sanitizeToJson(request.afterState());

    // 4. Build entity
    AuditLogEntity entity =
        AuditLogEntity.createNew(
            request.environmentId(),
            actorType,
            actorUserId,
            actorServiceId,
            request.action(),
            request.resourceType(),
            request.resourceId(),
            request.resourceName(),
            beforeJson,
            afterJson,
            request.reason(),
            effectiveIp,
            effectiveUserAgent,
            effectiveRequestId,
            now);

    // 5. Save (no policy check — factory đã validate)
    repo.save(entity);
  }
}
