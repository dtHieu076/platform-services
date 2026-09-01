package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.GenerateServiceCredentialCommand;
import com.workflowplatform.core.integration.application.view.CredentialCreatedView;

public interface GenerateServiceCredentialUseCase {
    CredentialCreatedView execute(GenerateServiceCredentialCommand command);
}
