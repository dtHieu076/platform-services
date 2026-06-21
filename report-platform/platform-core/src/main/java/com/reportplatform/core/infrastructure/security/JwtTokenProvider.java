package com.reportplatform.core.infrastructure.security;

import com.reportplatform.core.admin.AdminUserEntity;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider {

    public String generateToken(AdminUserEntity admin) {
        throw new UnsupportedOperationException("pending");
    }
}