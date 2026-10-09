package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.ActivateServiceCommand;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.ActivateServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.integration.domain.policy.ServiceLifecyclePolicy;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ActivateServiceHandler implements ActivateServiceUseCase {

  private final ServiceRepositoryPort services;
  private final EnvironmentResolverPort environments;
  private final ServiceLifecyclePolicy policy;
  private final ServiceViewMapper mapper;
  private final ClockPort clock;

  @Override
  public ServiceDetailView execute(ActivateServiceCommand command) {
    var environmentId = environments.resolve(command.environment());
    var service = services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
    policy.validateCanActivate(service.status());
    return mapper.toDetail(services.save(service.activate(clock.now())));
  }
}
