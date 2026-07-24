package com.reportplatform.core.reportdefinition.application.port.out;

import com.reportplatform.core.reportdefinition.application.query.ListReportDefinitionsQuery;
import com.reportplatform.core.reportdefinition.application.view.PageView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.util.Optional;

public interface ReportDefinitionReadModel {
    Optional<ReportDefinitionView> findDetail(ReportDefinitionId id);
    Optional<VersionView> findVersion(ReportDefinitionId defId, ReportDefinitionVersionId versionId);
    PageView<ReportDefinitionSummaryView> search(ListReportDefinitionsQuery query);
}
