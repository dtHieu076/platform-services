package com.reportplatform.core.auditlog.application.usecase;

import com.reportplatform.core.auditlog.application.port.in.SearchAuditLogsUseCase;
import com.reportplatform.core.auditlog.application.port.out.AuditLogReadModel;
import com.reportplatform.core.auditlog.application.query.SearchAuditLogsQuery;
import com.reportplatform.core.auditlog.application.view.AuditLogView;
import com.reportplatform.core.auditlog.application.view.PageView;

import java.util.Objects;

public final class SearchAuditLogsUseCaseImpl implements SearchAuditLogsUseCase {

    private final AuditLogReadModel readModel;

    public SearchAuditLogsUseCaseImpl(AuditLogReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public PageView<AuditLogView> execute(SearchAuditLogsQuery query) {
        return readModel.search(Objects.requireNonNull(query, "query"));
    }
}
