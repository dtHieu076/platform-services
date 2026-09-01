package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.port.in.QuerySystemLogsUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.SystemLogQueryPort;
import com.workflowplatform.core.systemconfig.application.query.SystemLogQuery;
import com.workflowplatform.core.systemconfig.application.view.SystemLogPage;

public final class QuerySystemLogsHandler implements QuerySystemLogsUseCase {
    private final SystemLogQueryPort queryPort;

    public QuerySystemLogsHandler(SystemLogQueryPort queryPort) {
        this.queryPort = queryPort;
    }

    @Override
    public SystemLogPage execute(SystemLogQuery query) {
        return queryPort.query(query);
    }
}
