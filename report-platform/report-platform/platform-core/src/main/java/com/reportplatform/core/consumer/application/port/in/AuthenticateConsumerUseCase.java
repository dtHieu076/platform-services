package com.reportplatform.core.consumer.application.port.in;

import com.reportplatform.core.consumer.application.command.AuthenticateConsumerCommand;
import com.reportplatform.core.consumer.application.view.AuthenticatedConsumerView;

public interface AuthenticateConsumerUseCase {
    AuthenticatedConsumerView execute(AuthenticateConsumerCommand command);
}
