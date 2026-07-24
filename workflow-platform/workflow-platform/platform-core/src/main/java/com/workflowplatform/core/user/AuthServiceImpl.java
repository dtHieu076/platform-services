package com.workflowplatform.core.user;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.infrastructure.http.HttpProbeService;
import com.workflowplatform.core.infrastructure.security.JwtService;
import com.workflowplatform.core.user.dto.LoginRequest;
import com.workflowplatform.core.user.dto.LoginResponse;
import com.workflowplatform.core.user.dto.SsoConfigRequest;
import com.workflowplatform.core.user.dto.SsoTestConnectionResponse;
import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.workflowplatform.core.common.exception.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Implements UC-52 (SSO configuration). Local-account authentication
 * (handled by JwtAuthenticationFilter and password login, outside this
 * scaffold's controller surface) always remains available as a fallback
 * per the use case's exception flow.
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SystemConfigStore systemConfigStore;
    private final HttpProbeService httpProbeService;
    private final AuditLogWriter auditLogWriter;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserTeamScopeRepository userTeamScopeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    @Transactional
    public Map<String, Object> configureSso(SsoConfigRequest request) {
        // Step 1: persist the SSO configuration via the shared system config store
        systemConfigStore.saveGroup("security", Map.of(
                "sso.issuer_url", request.getIssuerUrl(), "sso.client_id", request.getClientId(),
                "sso.client_secret", request.getClientSecret(), "sso.enabled", String.valueOf(true)));

        // Step 2: audit log — the SSO client secret is masked at storage level
        // (is_secret=true handled by the store)
        auditLogWriter.write(null, "config.update", "sso_config", "sso", "sso", null,
                Map.of("issuerUrl", request.getIssuerUrl(), "clientId", request.getClientId()), null);

        return Map.of("configured", true, "issuerUrl", request.getIssuerUrl());
    }

    @Override
    public SsoTestConnectionResponse testSsoConnection(SsoConfigRequest request) {
        // Step 1: Probe the issuer's well-known OIDC discovery endpoint
        String discoveryUrl = request.getIssuerUrl().replaceAll("/+$", "") + "/.well-known/openid-configuration";
        HttpProbeService.ProbeResult result = httpProbeService.get(discoveryUrl, Duration.ofSeconds(5));

        // Step 2: Compile a human-readable diagnostic message directly from the probe
        // outcome
        String message = result.success()
                ? "SSO connection test succeeded. Latency: " + result.latencyMs() + "ms"
                : "SSO connection test failed. Error: " + result.errorMessage();

        // Step 3: Build the response reports reachability
        SsoTestConnectionResponse response = new SsoTestConnectionResponse();
        response.setSuccess(result.success());
        response.setMessage(message);
        return response;
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {
        // 1. Tìm kiếm tài khoản theo email
        UserEntity user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.UNAUTHENTICATED, "Email hoặc mật khẩu không chính xác"));

        // 2. Kiểm tra trạng thái tài khoản
        if ("disabled".equals(user.getStatus()) || user.getDeletedAt() != null) {
            throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Tài khoản đã bị vô hiệu hóa");
        }

        // 3. Khớp mật khẩu mã hóa
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Email hoặc mật khẩu không chính xác");
        }

        // 4. Lấy danh sách vai trò và phân quyền đội ngũ
        Set<String> roles = userRoleRepository.findRoleNamesByUserId(user.getId());
        Set<UUID> teamIds = userTeamScopeRepository.findTeamIdsByUserId(user.getId());

        // 5. Sinh mã JWT Token từ cấu trúc hạ tầng có sẵn
        String token = jwtService.issue(user.getId(), user.getEmail(), roles, teamIds);

        // 6. Cập nhật thời điểm đăng nhập gần nhất
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .roles(roles)
                .build();
    }
}
