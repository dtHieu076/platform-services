package com.reportplatform.core.incomingdata.application.port.in;

import com.reportplatform.core.incomingdata.application.command.ReceiveIncomingDataCommand;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;

public interface ReceiveIncomingDataUseCase {
    IncomingDataView execute(ReceiveIncomingDataCommand command);
}
