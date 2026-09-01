package com.workflowplatform.core.dashboard.infrastructure.transaction;

import com.workflowplatform.core.dashboard.application.port.in.GetServicePerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.query.GetServicePerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.view.ServicePerformanceView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalGetServicePerformanceReportUseCase implements GetServicePerformanceReportUseCase {
    private final GetServicePerformanceReportUseCase delegate;
    public TransactionalGetServicePerformanceReportUseCase(GetServicePerformanceReportUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true) public List<ServicePerformanceView> execute(GetServicePerformanceReportQuery query) { return delegate.execute(query); }
}
