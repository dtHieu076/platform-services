package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.ListServiceHealthChecksUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceHealthCheckRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceHealthChecksQuery;
import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListServiceHealthChecksHandler implements ListServiceHealthChecksUseCase {

  private final ServiceHealthCheckRepositoryPort healthChecks;

  @Override
  public List<ServiceHealthCheckView> execute(ListServiceHealthChecksQuery query) {
    return healthChecks.list(query);
  }
}
