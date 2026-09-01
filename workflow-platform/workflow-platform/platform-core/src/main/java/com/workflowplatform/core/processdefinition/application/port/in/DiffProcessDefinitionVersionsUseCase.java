package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.query.DiffProcessDefinitionVersionsQuery;
import com.workflowplatform.core.processdefinition.application.view.VersionDiffView;

public interface DiffProcessDefinitionVersionsUseCase {
    VersionDiffView execute(DiffProcessDefinitionVersionsQuery input);
}
