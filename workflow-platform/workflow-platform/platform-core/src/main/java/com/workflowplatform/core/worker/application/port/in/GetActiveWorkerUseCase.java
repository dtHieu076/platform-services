package com.workflowplatform.core.worker.application.port.in;

import com.workflowplatform.core.worker.application.query.GetActiveWorkerQuery;
import com.workflowplatform.core.worker.application.view.ActiveWorkerView;
import java.util.Optional;

public interface GetActiveWorkerUseCase {
    Optional<ActiveWorkerView> execute(GetActiveWorkerQuery query);
}
