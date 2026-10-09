package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.mapper.EnvironmentViewMapper;
import com.workflowplatform.core.systemconfig.application.port.in.ListEnvironmentsUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.EnvironmentRepository;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public final class ListEnvironmentsHandler implements ListEnvironmentsUseCase {

  private final EnvironmentRepository repository;
  private final EnvironmentViewMapper mapper;

  public List<EnvironmentView> execute() {
    return repository.findAll().stream().map(mapper::toView).toList();
  }
}
