package com.workflowplatform.core.worker.application.port.in;

import com.workflowplatform.core.worker.application.query.ListWorkersQuery;
import com.workflowplatform.core.worker.application.view.WorkerView;
import java.util.List;

public interface ListWorkersUseCase {
    List<WorkerView> execute(ListWorkersQuery query);
}
