package com.reportplatform.core.auditlog.infrastructure.messaging;

import com.reportplatform.core.auditlog.application.command.RecordAuditCommand;
import com.reportplatform.core.auditlog.application.port.in.RecordAuditUseCase;
import com.reportplatform.core.auditlog.application.port.out.AuditActor;
import com.reportplatform.core.auditlog.application.port.out.CurrentActorProvider;
import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditResult;
import com.reportplatform.core.shared.domain.AuditActorHint;
import com.reportplatform.core.shared.domain.AuditableEvent;

import org.springframework.context.event.EventListener;

import java.util.Objects;

/**
 * Cầu nối CHUNG: mọi AuditableEvent → 1 dòng audit. Làm 1 lần, dùng cho mọi feature.
 *
 * <p>@EventListener THƯỜNG (đồng bộ, cùng thread & cùng transaction với caller).
 * RecordAuditUseCase (REQUIRED) JOIN tx của caller.
 *
 * <p>Actor: ưu tiên actorHint trong payload (vd login — context chưa có actor);
 * nếu null thì lấy từ SecurityContext. Result: theo event.auditSucceeded().
 */
public final class AuditRecordingListener {

    private final RecordAuditUseCase recordAuditUseCase;
    private final CurrentActorProvider actorProvider;

    public AuditRecordingListener(RecordAuditUseCase recordAuditUseCase,
                                  CurrentActorProvider actorProvider) {
        this.recordAuditUseCase = Objects.requireNonNull(recordAuditUseCase, "recordAuditUseCase");
        this.actorProvider = Objects.requireNonNull(actorProvider, "actorProvider");
    }

    @EventListener
    public void on(AuditableEvent event) {
        AuditActor actor = resolveActor(event);
        AuditResult result = event.auditSucceeded() ? AuditResult.SUCCESS : AuditResult.FAILURE;
        recordAuditUseCase.execute(new RecordAuditCommand(
                actor.actorType(),
                actor.actorId(),
                actor.actorLabel(),
                event.auditAction(),
                result,
                event.targetType(),
                event.targetId(),
                null,
                event.metadataJson()
        ));
    }

    private AuditActor resolveActor(AuditableEvent event) {
        AuditActorHint hint = event.actorHint();
        if (hint != null) {
            return new AuditActor(ActorType.valueOf(hint.actorType()), hint.actorId(), hint.actorLabel());
        }
        return actorProvider.currentActor();
    }
}