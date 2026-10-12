package com.workflowplatform.core.systemconfig.service.impl;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.systemconfig.dto.request.CreateEnvironmentRequest;
import com.workflowplatform.core.systemconfig.dto.response.EnvironmentResponse;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.mapper.EnvironmentMapper;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import com.workflowplatform.core.systemconfig.service.EnvironmentService;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class EnvironmentServiceImpl implements EnvironmentService {

  private final EnvironmentRepository repo;

  // ============================================================
  // 1. CREATE
  // ============================================================

  @Override
  public EnvironmentResponse create(CreateEnvironmentRequest request) {
    Objects.requireNonNull(request, "request");

    String normalizedName = request.name().trim().toLowerCase(java.util.Locale.ROOT);

    if (repo.existsByName(normalizedName)) {
      throw BusinessException.of(
          ErrorCode.ENVIRONMENT_NAME_EXISTS, "Environment name already exists");
    }

    EnvironmentEntity entity =
        EnvironmentEntity.create(
            request.name(),
            request.displayName(),
            request.description(),
            Boolean.TRUE.equals(request.isProduction()));

    return EnvironmentMapper.toResponse(repo.save(entity));
  }

  // ============================================================
  // 2. LIST
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public List<EnvironmentResponse> list() {
    return repo.findAll().stream().map(EnvironmentMapper::toResponse).toList();
  }
}
