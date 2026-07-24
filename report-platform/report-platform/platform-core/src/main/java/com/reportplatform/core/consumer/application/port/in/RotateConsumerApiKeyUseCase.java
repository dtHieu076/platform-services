package com.reportplatform.core.consumer.application.port.in;

import com.reportplatform.core.consumer.application.command.RotateConsumerApiKeyCommand;
import com.reportplatform.core.consumer.application.view.ConsumerRegisteredView;

public interface RotateConsumerApiKeyUseCase {
    ConsumerRegisteredView execute(RotateConsumerApiKeyCommand command);
}
