package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.UserActivityHistoryView;
import com.workflowplatform.core.identityaccess.user.application.query.GetUserActivityHistoryQuery;

public interface GetUserActivityHistoryUseCase {
    UserActivityHistoryView execute(GetUserActivityHistoryQuery command);
}
