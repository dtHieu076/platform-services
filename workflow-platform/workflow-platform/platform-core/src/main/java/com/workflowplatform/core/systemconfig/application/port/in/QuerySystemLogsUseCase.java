package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.query.SystemLogQuery;
import com.workflowplatform.core.systemconfig.application.view.SystemLogPage;

public interface QuerySystemLogsUseCase {
    SystemLogPage execute(SystemLogQuery query);
}
