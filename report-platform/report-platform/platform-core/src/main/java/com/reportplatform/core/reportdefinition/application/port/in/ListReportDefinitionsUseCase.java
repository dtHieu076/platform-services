package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.query.ListReportDefinitionsQuery;
import com.reportplatform.core.reportdefinition.application.view.PageView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;

public interface ListReportDefinitionsUseCase {
    PageView<ReportDefinitionSummaryView> execute(ListReportDefinitionsQuery query);
}
