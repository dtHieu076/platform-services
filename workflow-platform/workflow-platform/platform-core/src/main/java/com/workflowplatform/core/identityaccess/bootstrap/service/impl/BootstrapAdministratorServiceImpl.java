package com.workflowplatform.core.identityaccess.bootstrap.service.impl;

import com.workflowplatform.core.identityaccess.bootstrap.dto.request.BootstrapAdministratorRequest;
import com.workflowplatform.core.identityaccess.bootstrap.dto.response.BootstrapAdministratorResponse;
import com.workflowplatform.core.identityaccess.bootstrap.service.BootstrapAdministratorService;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.entity.UserRoleEntity;
import com.workflowplatform.core.identityaccess.user.integration.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRoleRepository;
import com.workflowplatform.core.shared.port.ClockPort;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BootstrapAdministratorServiceImpl implements BootstrapAdministratorService {

    private static final String PLATFORM_ADMIN_ROLE = "platform_admin";

    private final UserRepository users;
    private final UserRoleRepository roles;
    private final PasswordHashPort passwordHash;
    private final ClockPort clock;

    @Override
    public BootstrapAdministratorResponse bootstrap(BootstrapAdministratorRequest request) {

        UserEntity account = users.findByEmail(request.email()).orElse(null);
        boolean created = account == null;

        if (created) {
            account = UserEntity.createNew(
                            request.email(),
                    request.displayName(),
                    passwordHash.hash(request.configuredPassword()));
        }

        // Admin bootstrap được tin tưởng — luôn verify email
        // (bao gồm cả trường hợp admin đã tồn tại nhưng chưa verify do upgrade)
        if (account.getEmailVerifiedAt() == null) {
            account.verifyEmail(clock.now());
        }
        account = users.save(account);

        UUID userId = account.getId();
        boolean roleAdded = false;

        if (!roles.existsByUserIdAndRoleName(userId, PLATFORM_ADMIN_ROLE)) {
            Set<String> currentRoles = new HashSet<>(roles.findRoleNamesByUserId(userId));
            currentRoles.add(PLATFORM_ADMIN_ROLE);
            roles.deleteByUserId(userId);
            currentRoles.forEach(r -> roles.save(UserRoleEntity.create(userId, r)));
            roleAdded = true;
        }

        return new BootstrapAdministratorResponse(
                userId, account.getEmail(), created, roleAdded);
    }
}