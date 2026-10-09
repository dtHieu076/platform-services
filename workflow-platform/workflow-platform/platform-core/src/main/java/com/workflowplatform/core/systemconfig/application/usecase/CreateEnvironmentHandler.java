package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.shared.application.error.*;
import com.workflowplatform.core.systemconfig.application.command.CreateEnvironmentCommand;
import com.workflowplatform.core.systemconfig.application.mapper.EnvironmentViewMapper;
import com.workflowplatform.core.systemconfig.application.port.in.CreateEnvironmentUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.EnvironmentRepository;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import com.workflowplatform.core.systemconfig.domain.model.Environment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CreateEnvironmentHandler implements CreateEnvironmentUseCase {

  private final EnvironmentRepository repository;
  private final EnvironmentViewMapper mapper;

  public EnvironmentView execute(CreateEnvironmentCommand c) {
    if (repository.findByName(c.name()).isPresent())
      throw BusinessException.of(
          ErrorCode.ENVIRONMENT_NAME_EXISTS, "Environment name already exists");

    Environment saved =
        repository.save(
            Environment.create(c.name(), c.displayName(), c.description(), c.production()));

    return mapper.toView(saved);
  }
}
