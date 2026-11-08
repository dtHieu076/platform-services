package com.workflowplatform.core.systemconfig.service.impl;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class EnvironmentResolverImpl implements EnvironmentResolver {

    private final EnvironmentRepository repository;
    private final ActorContextPort actorContext;

    @Override
    public UUID resolve(String environmentName) {
        if (environmentName == null || environmentName.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Environment header is required");
        }

        EnvironmentEntity env = repository
                .findByName(environmentName.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.VALIDATION_ERROR,
                                "Unknown environment: " + environmentName));

        // 1. Thêm check: Nếu là Platform Admin thì được phép truy cập mọi Environment
        var actorOpt = actorContext.findCurrentActor();
        if (actorOpt.isPresent() && actorOpt.get().isPlatformAdmin()) {
            return env.getId();
        }

        // 2. Check Organization cho User/Service thường (giữ nguyên logic cũ)
        Optional<UUID> actorOrg = actorContext.findCurrentOrganizationId();
        if (actorOrg.isPresent()
                && env.getOrganizationId() != null
                && !actorOrg.get().equals(env.getOrganizationId())) {
            throw BusinessException.of(
                    ErrorCode.ACCESS_DENIED, "Environment does not belong to current organization");
        }

        return env.getId();
    }
}