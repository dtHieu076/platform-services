package com.reportplatform.core.incomingdata.application.port.in;

import com.reportplatform.core.incomingdata.application.command.ClaimIncomingDataCommand;
import com.reportplatform.core.incomingdata.application.view.IncomingDataWithPayloadView;

public interface ClaimIncomingDataUseCase {
    IncomingDataWithPayloadView execute(ClaimIncomingDataCommand command);
}
