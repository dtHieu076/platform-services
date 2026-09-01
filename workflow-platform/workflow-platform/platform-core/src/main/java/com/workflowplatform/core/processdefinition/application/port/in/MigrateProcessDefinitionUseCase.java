package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.MigrateProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.view.MigrationRequestView;

public interface MigrateProcessDefinitionUseCase {
    MigrationRequestView execute(MigrateProcessDefinitionCommand input);
}
