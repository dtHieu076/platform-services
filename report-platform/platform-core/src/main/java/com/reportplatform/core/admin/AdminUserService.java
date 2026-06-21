package com.reportplatform.core.admin;

import com.reportplatform.core.admin.dto.AdminLoginRequest;
import com.reportplatform.core.admin.dto.AdminLoginResponse;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final AdminUserRepository adminUserRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    /**
     * FUNCTION: login(AdminLoginRequest request)
     *
     * PRE-CONDITIONS:
     * - request.username is not blank (enforced by @NotBlank at DTO level)
     * - request.password is not blank (enforced by @NotBlank at DTO level)
     *
     * STEPS:
     * 1. Look up AdminUserEntity by username via
     * adminUserRepository.findByUsername()
     * -> if not found, throw BusinessException(AUTH_001, 401 UNAUTHORIZED)
     * 2. Verify raw password against stored passwordHash via
     * passwordEncoder.matches()
     * -> if mismatch, throw BusinessException(AUTH_001, 401 UNAUTHORIZED)
     * [Same error code as step 1 — intentional: never reveal whether username
     * or password is wrong]
     * 3. Check entity.status == ACTIVE
     * -> if DISABLED, throw BusinessException(AUTH_002, 403 FORBIDDEN)
     * 4. Generate JWT token via jwtTokenProvider.generateToken(entity)
     * 5. Build and return AdminLoginResponse{accessToken, tokenType="Bearer",
     * username, role}
     *
     * POST-CONDITIONS:
     * - A valid JWT token has been issued for the authenticated admin
     * - No state change to DB (read-only operation)
     *
     * EXCEPTIONS:
     * - AUTH_001: Invalid credentials → 401 UNAUTHORIZED
     * (username not found OR password mismatch — merged to prevent user
     * enumeration)
     * - AUTH_002: Account disabled → 403 FORBIDDEN
     */
    public AdminLoginResponse login(AdminLoginRequest request) {
        AdminUserEntity admin = adminUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(
                        "AUTH_001",
                        "Invalid username or password",
                        HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(request.getPassword(), admin.getPasswordHash())) {
            throw new BusinessException(
                    "AUTH_001",
                    "Invalid username or password",
                    HttpStatus.UNAUTHORIZED);
        }

        if (admin.getStatus() != AdminUserEntity.AdminStatus.ACTIVE) {
            throw new BusinessException(
                    "AUTH_002",
                    "Admin account is disabled",
                    HttpStatus.FORBIDDEN);
        }

        String accessToken = jwtTokenProvider.generateToken(admin);

        return AdminLoginResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .username(admin.getUsername())
                .role(admin.getRole().name())
                .build();
    }
}

/*
 * Ghi chú quan trọng — bạn cần làm khi bổ sung BusinessException:
 * Constructor mình dùng là BusinessException(String errorCode, String message,
 * HttpStatus httpStatus) — đúng theo xác nhận trong logic-contracts.txt (dòng
 * 1586–1595: "constructor BẮT BUỘC phải có message"). Nếu class
 * BusinessException hiện tại của bạn chưa có constructor này (ví dụ chỉ có
 * (errorCode, httpStatus) hoặc thêm details), cần:
 * 
 * Thêm overload (String errorCode, String message, HttpStatus httpStatus), hoặc
 * Sửa lại 3 lệnh throw new BusinessException(...) ở trên cho khớp chữ ký thật.
 * 
 * 2 điểm cần bạn xác nhận thêm:
 * 
 * PasswordEncoder — mình giả định bean PasswordEncoder (BCrypt) đã được khai
 * báo ở đâu đó trong SecurityConfig (theo ARCHITECTURE.md mục 3.2). Nếu chưa
 * có, Spring sẽ fail khi autowire — cần thêm @Bean PasswordEncoder
 * passwordEncoder() { return new BCryptPasswordEncoder(); }.
 * JwtTokenProvider mình đặt tạm interface tối thiểu (1 method generateToken) để
 * AdminUserService compile được — chữ ký này có khớp với phần
 * infrastructure/security mà bạn dự định code không, hay bạn muốn đổi
 * tên/return type (ví dụ trả về object có expiresAt)?
 */