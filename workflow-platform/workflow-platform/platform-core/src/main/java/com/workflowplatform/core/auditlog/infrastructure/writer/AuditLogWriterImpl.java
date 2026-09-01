package com.workflowplatform.core.auditlog.infrastructure.writer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogWritePort;
import com.workflowplatform.core.auditlog.application.port.out.CurrentAuditActorPort;
import com.workflowplatform.core.auditlog.domain.model.AuditLog;
import com.workflowplatform.core.auditlog.domain.policy.AuditLogAppendOnlyPolicy;
import com.workflowplatform.core.auditlog.domain.valueobject.AuditAction;
import com.workflowplatform.core.auditlog.domain.valueobject.AuditActor;
import com.workflowplatform.core.auditlog.domain.valueobject.AuditResource;
import com.workflowplatform.core.auditlog.domain.valueobject.AuditSnapshot;
import com.workflowplatform.core.auditlog.infrastructure.request.HttpAuditRequestMetadataAdapter;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Instant;
import java.util.Objects;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service trung tâm thực thi ghi log kiểm toán bất biến (APPEND-ONLY - BR-004).
 */
public class AuditLogWriterImpl implements AuditLogWriter {

    private final AuditLogWritePort writePort;
    private final CurrentAuditActorPort currentAuditActorPort;
    private final HttpAuditRequestMetadataAdapter requestMetadataAdapter;
    private final AuditLogAppendOnlyPolicy policy;
    @SuppressWarnings("unused")
    private final ObjectMapper objectMapper;
    private final ClockPort clockPort;

    public AuditLogWriterImpl(
            AuditLogWritePort writePort,
            CurrentAuditActorPort currentAuditActorPort,
            HttpAuditRequestMetadataAdapter requestMetadataAdapter,
            AuditLogAppendOnlyPolicy policy,
            ObjectMapper objectMapper,
            ClockPort clockPort
    ) {
        this.writePort = Objects.requireNonNull(writePort, "writePort");
        this.currentAuditActorPort = currentAuditActorPort;
        this.requestMetadataAdapter = requestMetadataAdapter;
        this.policy = Objects.requireNonNull(policy, "policy");
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
        this.clockPort = Objects.requireNonNull(clockPort, "clockPort");
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void write(AppendAuditLogCommand command) {
        if (command == null) {
            return;
        }

        Instant now = clockPort.now();
        String effectiveIp = command.ipAddress();
        String effectiveUserAgent = command.userAgent();
        String effectiveRequestId = command.requestId();

        // Tự động bổ sung Metadata từ HTTP Context nếu command chưa có
        if (requestMetadataAdapter != null) {
            var metadata = requestMetadataAdapter.currentMetadata();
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
        }

        // Xác định chủ thể (Actor)
        AuditActor actor;
        if (command.actorType() != null && !command.actorType().isBlank()) {
            actor = AuditActor.of(command.actorType(), command.actorUserId(), command.actorServiceId());
        } else if (currentAuditActorPort != null) {
            actor = currentAuditActorPort.currentActor();
        } else {
            actor = AuditActor.system();
        }

        AuditLog auditLog = AuditLog.createNew(
                command.environmentId(),
                actor,
                AuditAction.of(command.action()),
                AuditResource.of(command.resourceType(), command.resourceId(), command.resourceName()),
                AuditSnapshot.fromMap(command.beforeState()),
                AuditSnapshot.fromMap(command.afterState()),
                command.reason(),
                effectiveIp,
                effectiveUserAgent,
                effectiveRequestId,
                now
        );

        policy.validateNew(auditLog);
        writePort.save(auditLog);
    }
}