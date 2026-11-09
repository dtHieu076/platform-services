package com.workflowplatform.core.identityaccess.bootstrap;

import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.integration.port.UserSecurityPort;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRoleRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

    private static final String PLATFORM_ADMIN_ROLE = "platform_admin";

    private final UserRepository users;
    private final UserRoleRepository roles;
    private final UserSecurityPort security;
    private final ClockPort clock;

    @Value("${platform.security.admin.email}")
    private String adminEmail;

    @Value("${platform.security.admin.password}")
    private String adminPassword;

    @Value("${platform.security.admin.display-name}")
    private String adminDisplayName;

    @Override
    @Transactional
    public void run(String... args) {
        validateConfiguration();

        UserEntity account = users.findByEmail(adminEmail).orElse(null);
        boolean created = account == null;

        if (created) {
            account = UserEntity.createNew(adminEmail, adminDisplayName, security.hashPassword(adminPassword));
        }

        // Admin bootstrap được tin tưởng — luôn verify email
        // (bao gồm cả trường hợp admin đã tồn tại nhưng chưa verify do upgrade)
        if (account.getEmailVerifiedAt() == null) {
            account.verifyEmail(clock.now());
        }
        account = users.save(account);

        UUID userId = account.getId();
        boolean roleAdded = ensurePlatformAdminRole(userId);

        logResult(new BootstrapResult(userId, account.getEmail(), created, roleAdded));
    }

    // ============================================================
    // INTERNAL
    // ============================================================

    private void validateConfiguration() {
        if (isBlank(adminEmail)) {
            throw new IllegalStateException("platform.security.admin.email must be configured");
        }
        if (isBlank(adminPassword)) {
            throw new IllegalStateException("platform.security.admin.password must be configured");
        }
        if (isBlank(adminDisplayName)) {
            throw new IllegalStateException("platform.security.admin.display-name must be configured");
        }
    }

    private boolean ensurePlatformAdminRole(UUID userId) {
        if (roles.existsByUserIdAndRoleName(userId, PLATFORM_ADMIN_ROLE)) {
            return false;
        }
        Set<String> nextRoles = new HashSet<>(roles.findRoleNamesByUserId(userId));
        nextRoles.add(PLATFORM_ADMIN_ROLE);
        roles.replaceRoles(userId, nextRoles);
        return true;
    }

    private void logResult(BootstrapResult result) {
        if (result.created()) {
            log.info("Khởi tạo tài khoản Admin mặc định hệ thống: {}", result.email());
        }
        if (result.platformAdminRoleAdded()) {
            log.info("Gán vai trò platform_admin cho tài khoản Admin thành công.");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** Nội bộ — không expose ra ngoài. */
    private record BootstrapResult(
            UUID userId, String email, boolean created, boolean platformAdminRoleAdded) {
    }
}