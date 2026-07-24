package com.reportplatform.core.auditlog.application.usecase;

import com.reportplatform.core.auditlog.application.port.in.GetAuditLogUseCase;
import com.reportplatform.core.auditlog.application.port.out.AuditLogReadModel;
import com.reportplatform.core.auditlog.application.query.GetAuditLogQuery;
import com.reportplatform.core.auditlog.application.view.AuditLogView;
import com.reportplatform.core.auditlog.domain.exception.AuditLogNotFoundException;
import com.reportplatform.core.auditlog.domain.model.AuditLogId;

import java.util.Objects;

public final class GetAuditLogUseCaseImpl implements GetAuditLogUseCase {

    private final AuditLogReadModel readModel;

    public GetAuditLogUseCaseImpl(AuditLogReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public AuditLogView execute(GetAuditLogQuery query) {
        Objects.requireNonNull(query, "query");
        AuditLogId id = AuditLogId.of(query.auditLogId());
        return readModel.findDetail(id).orElseThrow(() -> new AuditLogNotFoundException(id));
    }
}
