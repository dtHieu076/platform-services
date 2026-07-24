package com.reportplatform.core.auditlog.application.usecase;

import com.reportplatform.core.auditlog.application.command.RecordAuditCommand;
import com.reportplatform.core.auditlog.application.port.in.RecordAuditUseCase;
import com.reportplatform.core.auditlog.application.port.out.AuditLogRepository;
import com.reportplatform.core.auditlog.domain.model.AuditAction;
import com.reportplatform.core.auditlog.domain.model.AuditLog;

import java.util.Objects;

/**
 * §6 R4 — POJO thuần.
 * Ghi audit là fire-and-forget. Transactional decorator wrap để đảm bảo
 * insert nằm trong tx của caller (REQUIRED). Nếu caller rollback → audit
 * cũng rollback (đúng ngữ nghĩa: hành động thất bại → audit không cần).
 */
public final class RecordAuditUseCaseImpl implements RecordAuditUseCase {

    private final AuditLogRepository repository;

    public RecordAuditUseCaseImpl(AuditLogRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public void execute(RecordAuditCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        AuditLog log = AuditLog.record(
                cmd.actorType(),
                cmd.actorId(),
                cmd.actorLabel(),
                AuditAction.of(cmd.action()),
                cmd.result(),
                cmd.targetType(),
                cmd.targetId(),
                cmd.errorCode(),
                cmd.metadataJson()
        );
        repository.save(log);
    }
}
