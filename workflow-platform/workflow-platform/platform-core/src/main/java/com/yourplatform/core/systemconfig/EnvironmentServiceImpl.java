package com.yourplatform.core.systemconfig;

import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.systemconfig.dto.CreateEnvironmentRequest;
import com.yourplatform.core.systemconfig.dto.EnvironmentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/** Implements UC-44 (environment isolation/registration). */
@Service
@RequiredArgsConstructor
public class EnvironmentServiceImpl implements EnvironmentService {

    private final EnvironmentRepository environmentRepository;

    @Override
    @Transactional
    public EnvironmentResponse create(CreateEnvironmentRequest request) {
        // Step 1: reject duplicate environment names
        if (environmentRepository.findByName(request.getName()).isPresent()) {
            throw BusinessException.of(ErrorCode.ENVIRONMENT_NAME_EXISTS, "Environment name already exists");
        }

        // Step 2: persist the new environment
        EnvironmentEntity entity = new EnvironmentEntity();
        entity.setName(request.getName());
        entity.setDisplayName(request.getDisplayName());
        entity.setDescription(request.getDescription());
        entity.setIsProduction(request.getIsProduction() != null && request.getIsProduction());
        entity = environmentRepository.save(entity);

        return toResponse(entity);
    }

    @Override
    public List<EnvironmentResponse> list() {
        // Step 1: return every registered environment
        return environmentRepository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    private EnvironmentResponse toResponse(EnvironmentEntity entity) {
        EnvironmentResponse dto = new EnvironmentResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setDisplayName(entity.getDisplayName());
        dto.setDescription(entity.getDescription());
        dto.setIsProduction(entity.getIsProduction());
        return dto;
    }
}
