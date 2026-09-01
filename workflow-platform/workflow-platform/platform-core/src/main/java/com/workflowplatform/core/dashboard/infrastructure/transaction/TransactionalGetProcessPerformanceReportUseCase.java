package com.workflowplatform.core.dashboard.infrastructure.transaction;

import com.workflowplatform.core.dashboard.application.port.in.GetProcessPerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.query.GetProcessPerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalGetProcessPerformanceReportUseCase implements GetProcessPerformanceReportUseCase {
    private final GetProcessPerformanceReportUseCase delegate;
    public TransactionalGetProcessPerformanceReportUseCase(GetProcessPerformanceReportUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true) public List<ProcessPerformanceView> execute(GetProcessPerformanceReportQuery query) { return delegate.execute(query); }
}
