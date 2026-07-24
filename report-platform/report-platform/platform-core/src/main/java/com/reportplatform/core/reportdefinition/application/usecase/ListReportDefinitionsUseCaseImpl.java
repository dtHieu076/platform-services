package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.port.in.ListReportDefinitionsUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.query.ListReportDefinitionsQuery;
import com.reportplatform.core.reportdefinition.application.view.PageView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;

import java.util.Objects;

public final class ListReportDefinitionsUseCaseImpl implements ListReportDefinitionsUseCase {

    private final ReportDefinitionReadModel readModel;

    public ListReportDefinitionsUseCaseImpl(ReportDefinitionReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public PageView<ReportDefinitionSummaryView> execute(ListReportDefinitionsQuery q) {
        return readModel.search(Objects.requireNonNull(q, "query"));
    }
}
