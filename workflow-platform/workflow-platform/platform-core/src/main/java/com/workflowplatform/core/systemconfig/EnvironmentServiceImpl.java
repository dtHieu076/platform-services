package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.systemconfig.dto.CreateEnvironmentRequest;
import com.workflowplatform.core.systemconfig.dto.EnvironmentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service implementation for managing environments.
 */
@Service
@RequiredArgsConstructor
public class EnvironmentServiceImpl implements EnvironmentService {

    private final EnvironmentRepository environmentRepository;

    @Override
    @Transactional
    public EnvironmentResponse create(CreateEnvironmentRequest request) {
        // Step 1: Reject duplicate environment names
        if (environmentRepository.findByName(request.getName()).isPresent()) {
            throw BusinessException.of(ErrorCode.ENVIRONMENT_NAME_EXISTS, "Environment name already exists");
        }

        // Step 2: Persist the new environment entity
        EnvironmentEntity entity = new EnvironmentEntity();
        entity.setName(request.getName());
        entity.setDisplayName(request.getDisplayName());
        entity.setDescription(request.getDescription());

        // Step 2.1: Call the correct boolean Lombok setter
        entity.setProduction(request.getIsProduction() != null && request.getIsProduction());
        entity = environmentRepository.save(entity);

        return toResponse(entity);
    }

    @Override
    public List<EnvironmentResponse> list() {
        // Step 1: Return list of all registered environments
        return environmentRepository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    private EnvironmentResponse toResponse(EnvironmentEntity entity) {
        // Step 1: Map entity fields to standard response DTO
        EnvironmentResponse dto = new EnvironmentResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setDisplayName(entity.getDisplayName());
        dto.setDescription(entity.getDescription());

        // Step 1.1: Call the correct boolean Lombok is-getter
        dto.setIsProduction(entity.isProduction());
        return dto;
    }
}