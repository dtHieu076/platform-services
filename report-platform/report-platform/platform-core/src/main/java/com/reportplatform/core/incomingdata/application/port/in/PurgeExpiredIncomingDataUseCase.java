package com.reportplatform.core.incomingdata.application.port.in;

import com.reportplatform.core.incomingdata.application.command.PurgeExpiredCommand;
import com.reportplatform.core.incomingdata.application.view.PurgeResultView;

public interface PurgeExpiredIncomingDataUseCase {
    PurgeResultView execute(PurgeExpiredCommand command);
}
