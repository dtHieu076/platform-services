package com.reportplatform.core.consumer.application.port.in;

import com.reportplatform.core.consumer.application.command.RegisterConsumerCommand;
import com.reportplatform.core.consumer.application.view.ConsumerRegisteredView;

public interface RegisterConsumerUseCase {
    ConsumerRegisteredView execute(RegisterConsumerCommand command);
}
