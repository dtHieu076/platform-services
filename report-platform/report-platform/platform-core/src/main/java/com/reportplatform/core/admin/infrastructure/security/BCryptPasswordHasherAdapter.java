package com.reportplatform.core.admin.infrastructure.security;

import com.reportplatform.core.admin.application.port.out.PasswordHasher;
import com.reportplatform.core.admin.domain.model.PasswordHash;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Objects;

/**
 * Adapter dùng lại {@link PasswordEncoder} bean của Spring Security
 * (BCrypt config trong platform.security).
 */
public final class BCryptPasswordHasherAdapter implements PasswordHasher {

    private final PasswordEncoder encoder;

    public BCryptPasswordHasherAdapter(PasswordEncoder encoder) {
        this.encoder = Objects.requireNonNull(encoder);
    }

    @Override
    public PasswordHash hash(String rawPassword) {
        Objects.requireNonNull(rawPassword, "rawPassword");
        return PasswordHash.of(encoder.encode(rawPassword));
    }

    @Override
    public boolean matches(String rawPassword, PasswordHash hash) {
        if (rawPassword == null || hash == null) return false;
        return encoder.matches(rawPassword, hash.value());
    }
}
