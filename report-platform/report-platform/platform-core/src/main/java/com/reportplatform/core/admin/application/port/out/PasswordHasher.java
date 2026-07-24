package com.reportplatform.core.admin.application.port.out;

import com.reportplatform.core.admin.domain.model.PasswordHash;

/**
 * Port che giấu chi tiết BCrypt (hoặc bất kỳ hash function nào).
 * Domain nhận {@link PasswordHash} thuần string; application gọi qua port này
 * để hash rawPassword và so khớp.
 */
public interface PasswordHasher {
    PasswordHash hash(String rawPassword);
    boolean matches(String rawPassword, PasswordHash hash);
}
