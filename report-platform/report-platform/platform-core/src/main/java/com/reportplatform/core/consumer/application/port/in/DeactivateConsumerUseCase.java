package com.reportplatform.core.consumer.application.port.in;

import com.reportplatform.core.consumer.application.command.DeactivateConsumerCommand;
import com.reportplatform.core.consumer.application.view.ConsumerView;

public interface DeactivateConsumerUseCase {
    ConsumerView execute(DeactivateConsumerCommand command);
}
