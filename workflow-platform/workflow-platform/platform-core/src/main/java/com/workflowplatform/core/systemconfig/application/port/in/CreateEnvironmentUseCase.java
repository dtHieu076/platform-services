package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.command.CreateEnvironmentCommand;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;

public interface CreateEnvironmentUseCase {
    EnvironmentView execute(CreateEnvironmentCommand command);
}
