package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.mapper.ServiceCredentialViewMapper;
import com.workflowplatform.core.integration.application.port.in.ListServiceCredentialsUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceCredentialRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceCredentialsQuery;
import com.workflowplatform.core.integration.application.view.ServiceCredentialView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListServiceCredentialsHandler implements ListServiceCredentialsUseCase {

  private final ServiceCredentialRepositoryPort credentials;
  private final ServiceCredentialViewMapper mapper;

  @Override
  public List<ServiceCredentialView> execute(ListServiceCredentialsQuery query) {
    return credentials.findByServiceId(query.serviceId()).stream().map(mapper::toView).toList();
  }
}
