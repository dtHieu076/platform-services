package com.reportplatform.core.incomingdata.application.port.in;

import com.reportplatform.core.incomingdata.application.query.GetIncomingDataQuery;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;

public interface GetIncomingDataUseCase {
    IncomingDataView execute(GetIncomingDataQuery query);
}
