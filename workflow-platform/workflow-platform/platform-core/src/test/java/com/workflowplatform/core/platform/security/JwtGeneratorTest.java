package com.workflowplatform.core.platform.security;

import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@SpringBootTest
public class JwtGeneratorTest {

    @Autowired
    private JwtService jwtService;

    @Test
    public void generateAdminToken() {
        UUID adminUserId = UUID.fromString("00000000-0000-0000-0000-000000000001");

        String token = jwtService.issueToken(
                adminUserId.toString(),
                Map.of("roles", "platform_admin", "email", "admin@workflowplatform.com"),
                Duration.ofHours(8)
        );

        System.out.println("\n==================================================");
        System.out.println("MÃ ADMIN JWT:");
        System.out.println(token);
        System.out.println("==================================================\n");
    }

    @Test
    public void generateViewerToken() {
        UUID viewerUserId = UUID.fromString("00000000-0000-0000-0000-000000000003");

        String token = jwtService.issueToken(
                viewerUserId.toString(),
                Map.of("roles", "viewer", "email", "viewer@workflowplatform.com"),
                Duration.ofHours(8)
        );

        System.out.println("\n==================================================");
        System.out.println("MÃ VIEWER JWT:");
        System.out.println(token);
        System.out.println("==================================================\n");
    }
}