package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.query.MigratePreflightQuery;
import com.workflowplatform.core.processdefinition.application.view.MigrationPreflightView;

public interface MigratePreflightUseCase {
    MigrationPreflightView execute(MigratePreflightQuery input);
}
