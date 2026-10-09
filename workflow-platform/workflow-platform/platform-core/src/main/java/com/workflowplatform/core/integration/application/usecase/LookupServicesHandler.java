package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.LookupServicesUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceLookupView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class LookupServicesHandler implements LookupServicesUseCase {
  private final ServiceQueryPort queries;

  @Override
  public List<ServiceLookupView> execute(LookupServicesQuery query) {
    return queries.lookup(query);
  }
}
