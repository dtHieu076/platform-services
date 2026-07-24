package com.reportplatform.core.incomingdata.application.port.in;

import com.reportplatform.core.incomingdata.application.command.MarkConsumedCommand;

public interface MarkConsumedUseCase {
    void execute(MarkConsumedCommand command);
}
