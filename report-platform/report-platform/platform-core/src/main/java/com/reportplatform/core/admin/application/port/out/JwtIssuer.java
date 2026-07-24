package com.reportplatform.core.admin.application.port.out;

import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.Username;

import java.time.Instant;

/**
 * Port che giấu JWT library. Application chỉ nhận token + expiry.
 */
public interface JwtIssuer {
    IssuedToken issue(AdminId id, Username username, AdminRole role);

    record IssuedToken(String accessToken, Instant expiresAt) {}
}
