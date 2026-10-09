package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.DeleteServiceCommand;
import com.workflowplatform.core.integration.application.port.in.DeleteServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.domain.policy.ServiceLifecyclePolicy;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class DeleteServiceHandler implements DeleteServiceUseCase {

  private final ServiceRepositoryPort services;
  private final EnvironmentResolverPort environments;
  private final ServiceLifecyclePolicy policy;
  private final ClockPort clock;

  @Override
  public Void execute(DeleteServiceCommand command) {
    var environmentId = environments.resolve(command.environment());
    var service = services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
    policy.validateCanDelete(service.status());
    services.save(service.delete(clock.now()));
    return null;
  }
}
