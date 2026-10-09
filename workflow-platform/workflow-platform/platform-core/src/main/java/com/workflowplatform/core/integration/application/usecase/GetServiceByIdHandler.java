package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.GetServiceByIdUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class GetServiceByIdHandler implements GetServiceByIdUseCase {

  private final ServiceQueryPort queries;

  @Override
  public ServiceDetailView execute(GetServiceByIdQuery query) {
    return queries.detail(query);
  }
}
