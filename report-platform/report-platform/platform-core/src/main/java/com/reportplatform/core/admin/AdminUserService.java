package com.reportplatform.core.admin;

import com.reportplatform.core.admin.dto.AdminLoginRequest;
import com.reportplatform.core.admin.dto.AdminLoginResponse;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.infrastructure.security.util.JwtTokenProvider;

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

    public AdminLoginResponse login(AdminLoginRequest request) {
        AdminUserEntity admin = adminUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException("AUTH_001", "Invalid username or password", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(request.getPassword(), admin.getPasswordHash())) {
            throw new BusinessException("AUTH_001", "Invalid username or password", HttpStatus.UNAUTHORIZED);
        }

        if (admin.getStatus() != AdminUserEntity.AdminStatus.ACTIVE) {
            throw new BusinessException("AUTH_002", "Admin user account is disabled", HttpStatus.FORBIDDEN);
        }

        String token = jwtTokenProvider.generateToken(admin);

        return AdminLoginResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .username(admin.getUsername())
                .role(admin.getRole().name())
                .build();
    }
}
