package com.reportplatform.core.consumer.application.port.in;

import com.reportplatform.core.consumer.application.command.UpdateConsumerCommand;
import com.reportplatform.core.consumer.application.view.ConsumerView;

public interface UpdateConsumerUseCase {
    ConsumerView execute(UpdateConsumerCommand command);
}
