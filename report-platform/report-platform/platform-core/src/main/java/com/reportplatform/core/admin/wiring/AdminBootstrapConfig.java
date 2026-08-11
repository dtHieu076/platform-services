package com.reportplatform.core.admin.wiring;

import com.reportplatform.core.admin.application.port.out.AdminEventPublisher;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.port.out.PasswordHasher;
import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.PasswordHash;
import com.reportplatform.core.admin.domain.model.Username;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * US-02 Bootstrap: tạo super-admin đầu tiên nếu hệ thống CHƯA có super-admin nào.
 *
 * <p>KHÔNG seed bằng SQL hash cứng (không kiểm chứng được thuật toán) — thay vào đó
 * dùng {@link PasswordHasher} (BCrypt) của app để hash → đảm bảo login khớp 100%.
 * Idempotent: chạy lại nhiều lần vẫn an toàn (chỉ tạo 1 lần).
 *
 * <p>Cấu hình (application.properties / env), MẶC ĐỊNH TẮT để tránh tạo tài khoản
 * ngoài ý muốn ở production:
 * <pre>
 *   security.bootstrap.super-admin.enabled=true
 *   security.bootstrap.super-admin.username=superadmin
 *   security.bootstrap.super-admin.display-name=Super Administrator
 *   security.bootstrap.super-admin.password=${SUPER_ADMIN_PASSWORD:}
 * </pre>
 * Nếu password rỗng → bỏ qua (buộc set qua env, không để mật khẩu mặc định lọt prod).
 */
@Configuration
class AdminBootstrapConfig {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapConfig.class);
    @Bean
    ApplicationRunner superAdminSeeder(
            AdminRepository repository,
            PasswordHasher hasher,
            AdminEventPublisher publisher,
            @Value("${security.bootstrap.super-admin.enabled:false}") boolean enabled,
            @Value("${security.bootstrap.super-admin.username:superadmin}") String username,
            @Value("${security.bootstrap.super-admin.display-name:Super Administrator}") String displayName,
            @Value("${security.bootstrap.super-admin.password:}") String rawPassword) {
        return args -> {
            if (!enabled) {
                return;
            }
            if (rawPassword == null || rawPassword.isBlank()) {
                log.warn("[bootstrap] super-admin seeding BẬT nhưng thiếu password "
                        + "(security.bootstrap.super-admin.password / env SUPER_ADMIN_PASSWORD) → BỎ QUA.");
                return;
            }
            // Idempotent: đã có super-admin ACTIVE thì không tạo nữa.
            if (repository.countActiveByRole(AdminRole.SUPER_ADMIN) > 0) {
                log.info("[bootstrap] Đã tồn tại super-admin ACTIVE → bỏ qua seeding.");
                return;
            }
            Username u = Username.of(username);
            if (repository.existsByUsername(u)) {
                log.info("[bootstrap] Username '{}' đã tồn tại → bỏ qua seeding.", username);
                return;
            }
            PasswordHash hash = hasher.hash(rawPassword);
            Admin admin = Admin.create(u, displayName, hash, AdminRole.SUPER_ADMIN, null);
            Admin saved = repository.save(admin);
            publisher.publishAll(saved.pullDomainEvents());   // audit ADMIN_CREATED (actor=SYSTEM)
            log.warn("[bootstrap] Đã tạo super-admin '{}'. HÃY ĐỔI MẬT KHẨU NGAY sau lần đăng nhập đầu.", username);
        };
    }
}
