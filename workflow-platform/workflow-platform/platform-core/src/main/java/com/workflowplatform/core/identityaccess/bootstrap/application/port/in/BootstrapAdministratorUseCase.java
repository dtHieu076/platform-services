package com.workflowplatform.core.identityaccess.bootstrap.application.port.in;

import com.workflowplatform.core.identityaccess.bootstrap.application.command.BootstrapAdministratorCommand;
import com.workflowplatform.core.identityaccess.bootstrap.application.view.BootstrapAdministratorView;

public interface BootstrapAdministratorUseCase {

    BootstrapAdministratorView bootstrap(
            BootstrapAdministratorCommand command);
}
