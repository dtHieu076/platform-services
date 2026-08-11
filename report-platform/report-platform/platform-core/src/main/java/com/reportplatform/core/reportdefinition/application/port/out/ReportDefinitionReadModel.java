package com.reportplatform.core.reportdefinition.application.port.out;
import com.reportplatform.core.reportdefinition.application.query.ListReportDefinitionsQuery;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.reportdefinition.application.view.PageView;
import java.util.Optional;
public interface ReportDefinitionReadModel {
    Optional<ReportDefinitionView> findDetail(TenantId tenantId, ReportDefinitionId id);
    /** Internal cross-context lookup. Authorization remains at the calling context port. */
    Optional<ReportDefinitionView> findDetail(ReportDefinitionId id);
    Optional<VersionView> findVersion(TenantId tenantId, ReportDefinitionId defId,
                                      ReportDefinitionVersionId versionId);
    /** Internal cross-context lookup. Authorization remains at the calling context port. */
    Optional<VersionView> findVersion(ReportDefinitionId defId, ReportDefinitionVersionId versionId);
    PageView<ReportDefinitionSummaryView> search(ListReportDefinitionsQuery query);
}
