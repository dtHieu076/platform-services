package com.reportplatform.core.admin;

import com.reportplatform.core.admin.dto.AdminLoginRequest;
import com.reportplatform.core.admin.dto.AdminLoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final AdminUserRepository adminUserRepository;
    // private final JwtTokenProvider jwtTokenProvider;
    // private final PasswordEncoder passwordEncoder;

    /**
     * PRE-CONDITIONS:
     * - Username exists
     * - Password matches
     * - Account status is ACTIVE
     *
     * STEP 1: Find admin by username -> throw 401 UNAUTHORIZED
     * STEP 2: Verify password -> throw 401 UNAUTHORIZED
     * STEP 3: Check status ACTIVE -> throw 403 ACCOUNT_DISABLED
     * STEP 4: Generate JWT token
     *
     * POST-CONDITIONS:
     * - JWT token is generated and returned
     *
     * EXCEPTIONS:
     * - AUTH_001: Invalid credentials (401 UNAUTHORIZED)
     * - AUTH_002: Account disabled (403 ACCOUNT_DISABLED)
     */
    public AdminLoginResponse login(AdminLoginRequest request) {
        throw new UnsupportedOperationException("pending");
    }
}
