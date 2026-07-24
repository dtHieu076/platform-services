package com.workflowplatform.core.user;

import com.workflowplatform.core.user.UserEntity;
import com.workflowplatform.core.user.UserRepository;
import com.workflowplatform.core.user.UserRoleEntity;
import com.workflowplatform.core.user.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${platform.security.admin.email}")
    private String adminEmail;

    @Value("${platform.security.admin.password}")
    private String adminPassword;

    @Value("${platform.security.admin.display-name}")
    private String adminDisplayName;

    @Override
    @Transactional
    public void run(String... args) {
        // Tìm tài khoản Admin theo Email cấu hình
        Optional<UserEntity> existingAdmin = userRepository.findByEmail(adminEmail);
        UserEntity admin;

        if (existingAdmin.isEmpty()) {
            admin = new UserEntity();
            admin.setEmail(adminEmail);
            admin.setDisplayName(adminDisplayName);
            admin.setStatus("active");
            log.info("Khởi tạo tài khoản Admin mặc định hệ thống: {}", adminEmail);
        } else {
            admin = existingAdmin.get();
            admin.setDisplayName(adminDisplayName);
            log.info("Đồng bộ hóa cấu hình tài khoản Admin: {}", adminEmail);
        }

        // Mã hóa mật khẩu cấu hình từ YAML
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin = userRepository.save(admin);

        // Đảm bảo tài khoản được gán vai trò platform_admin
        Set<String> roles = userRoleRepository.findRoleNamesByUserId(admin.getId());
        if (!roles.contains("platform_admin")) {
            UserRoleEntity userRole = new UserRoleEntity();
            userRole.setUserId(admin.getId());
            // Vai trò 'platform_admin' đã được gieo trong V9__users_roles.sql
            userRole.setRoleName("platform_admin");
            userRole.setGrantedAt(Instant.now());
            userRoleRepository.save(userRole);
            log.info("Gán vai trò platform_admin cho tài khoản Admin thành công.");
        }
    }
}