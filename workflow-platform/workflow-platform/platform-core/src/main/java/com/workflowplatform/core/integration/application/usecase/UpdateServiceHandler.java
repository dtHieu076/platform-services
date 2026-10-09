package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.UpdateServiceCommand;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.UpdateServiceUseCase;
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
public class UpdateServiceHandler implements UpdateServiceUseCase {

  private final ServiceRepositoryPort services;
  private final EnvironmentResolverPort environments;
  private final ServiceViewMapper mapper;
  private final ClockPort clock;

  @Override
  public ServiceDetailView execute(UpdateServiceCommand command) {
    var environmentId = environments.resolve(command.environment());
    var service = services.findByIdAndEnvironment(command.serviceId(), environmentId).orElseThrow();
    return mapper.toDetail(
        services.save(
            service.update(
                command.displayName(),
                command.description(),
                command.ownerTeamId(),
                command.maxConcurrentTasks(),
                command.maxTasksPerSecond(),
                clock.now())));
  }
}
