package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.DeactivateServiceCommand;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.DeactivateServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class DeactivateServiceHandler implements DeactivateServiceUseCase {

  private final ServiceRepositoryPort services;
  private final EnvironmentResolverPort environments;
  private final ServiceViewMapper mapper;
  private final ClockPort clock;

  @Override
  public ServiceDetailView execute(DeactivateServiceCommand command) {
    var environmentId = environments.resolve(command.environment());
    var service = services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
    return mapper.toDetail(services.save(service.deactivate(clock.now())));
  }
}
