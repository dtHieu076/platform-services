package com.workflowplatform.core.systemconfig.service;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.CreateEnvironmentRequest;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.EnvironmentResponse;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class EnvironmentService {

  private final EnvironmentRepository repo;

  public EnvironmentResponse create(CreateEnvironmentRequest request) {
    Objects.requireNonNull(request, "request");

    String normalizedName = request.name().trim().toLowerCase(Locale.ROOT);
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
    return toResponse(repo.save(entity));
  }

  @Transactional(readOnly = true)
  public List<EnvironmentResponse> list() {
    return repo.findAll().stream().map(EnvironmentService::toResponse).toList();
  }

  private static EnvironmentResponse toResponse(EnvironmentEntity entity) {
    if (entity == null) {
      return null;
    }
    return new EnvironmentResponse(
        entity.getId(),
        entity.getName(),
        entity.getDisplayName(),
        entity.getDescription(),
        entity.isProduction(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}
