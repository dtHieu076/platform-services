package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.port.in.GetVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.query.GetVersionQuery;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.exception.VersionNotFoundException;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;

import java.util.Objects;

public final class GetVersionUseCaseImpl implements GetVersionUseCase {

    private final ReportDefinitionReadModel readModel;

    public GetVersionUseCaseImpl(ReportDefinitionReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public VersionView execute(GetVersionQuery q) {
        Objects.requireNonNull(q, "query");
        ReportDefinitionId defId = ReportDefinitionId.of(q.definitionId());
        ReportDefinitionVersionId vId = ReportDefinitionVersionId.of(q.versionId());
        return readModel.findVersion(defId, vId).orElseThrow(() -> new VersionNotFoundException(defId, vId));
    }
}
