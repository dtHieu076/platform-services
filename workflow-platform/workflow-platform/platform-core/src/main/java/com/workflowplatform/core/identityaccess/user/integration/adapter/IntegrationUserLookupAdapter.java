package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.integration.integration.port.UserLookupPort;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IntegrationUserLookupAdapter implements UserLookupPort {

    private final UserRepository repository;

    @Override
    public Optional<UserSummary> findById(UUID userId) {
        if (userId == null)
            return Optional.empty();
        return repository.findById(userId).map(this::toSummary);
    }

    @Override
    public Map<UUID, UserSummary> findAllByIds(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty())
            return Map.of();
        return repository.findAllById(ids).stream()
                .collect(Collectors.toMap(UserEntity::getId, this::toSummary, (a, b) -> a));
    }

    private UserSummary toSummary(UserEntity u) {
        return new UserSummary(u.getId(), u.getEmail(), u.getDisplayName());
    }
}