package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.query.GetReportDefinitionQuery;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;

public interface GetReportDefinitionUseCase {
    ReportDefinitionView execute(GetReportDefinitionQuery query);
}
