package com.workflowplatform.core.worker.application.usecase;

import com.workflowplatform.core.worker.application.mapper.WorkerViewMapper;
import com.workflowplatform.core.worker.application.port.in.GetActiveWorkerUseCase;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.application.query.GetActiveWorkerQuery;
import com.workflowplatform.core.worker.application.view.ActiveWorkerView;
import com.workflowplatform.core.worker.domain.valueobject.WorkerId;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class GetActiveWorkerHandler implements GetActiveWorkerUseCase {

  private final WorkerRegistryPort registry;
  private final WorkerViewMapper mapper;

  @Override
  public Optional<ActiveWorkerView> execute(GetActiveWorkerQuery query) {
    return registry.findActiveById(WorkerId.of(query.workerId())).map(mapper::toActiveView);
  }
}
