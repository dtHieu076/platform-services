package com.workflowplatform.core.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.util.Set;
import java.util.UUID;

@SpringBootTest
public class JwtGeneratorTest {

    @Autowired
    private JwtService jwtService;

    @Test
    public void generateAdminToken() {
        // Sử dụng đúng ID Admin bạn vừa tạo ở Bước 1
        UUID adminUserId = UUID.fromString("00000000-0000-0000-0000-000000000001");

        String token = jwtService.issue(
                adminUserId,
                "admin@workflowplatform.com",
                Set.of("platform_admin"), // Gán quyền cao nhất
                Set.of() // Không giới hạn team scope
        );

        System.out.println("\n==================================================");
        System.out.println("MÃ JWT QUYỀN CAO NHẤT (ADMIN JWT):");
        System.out.println(token);
        System.out.println("==================================================\n");
    }

    @Test
    public void generateViewerToken() {
        UUID viewerUserId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        String token = jwtService.issue(
                viewerUserId,
                "viewer@workflowplatform.com",
                Set.of("viewer"), // Quyền viewer thông thường
                Set.of());
        System.out.println("\n==================================================");
        System.out.println("MÃ VIEWER JWT:");
        System.out.println(token);
        System.out.println("==================================================\n");
    }
}