package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.port.in.GetReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.query.GetReportDefinitionQuery;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.domain.exception.ReportDefinitionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.shared.domain.vo.TenantId;
import java.util.Objects;

public final class GetReportDefinitionUseCaseImpl implements GetReportDefinitionUseCase {
    private final ReportDefinitionReadModel readModel;
    public GetReportDefinitionUseCaseImpl(ReportDefinitionReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }
    @Override
    public ReportDefinitionView execute(GetReportDefinitionQuery q) {
        Objects.requireNonNull(q, "query");
        TenantId tenantId = TenantId.of(q.tenantId());
        ReportDefinitionId id = ReportDefinitionId.of(q.definitionId());
        return readModel.findDetail(tenantId, id).orElseThrow(() -> new ReportDefinitionNotFoundException(id));
    }
}
