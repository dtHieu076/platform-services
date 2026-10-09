package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.ListServicesUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.view.ServicePageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListServicesHandler implements ListServicesUseCase {

  private final ServiceQueryPort queries;

  @Override
  public ServicePageView execute(ListServicesQuery query) {
    return queries.list(query);
  }
}
