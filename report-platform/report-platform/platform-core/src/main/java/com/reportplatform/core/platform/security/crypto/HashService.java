package com.reportplatform.core.platform.security.crypto;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/** Băm & so khớp mật khẩu/API key bằng BCrypt. Không phụ thuộc domain. */
@Component
public class HashService {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    public String hash(String raw) { return encoder.encode(raw); }
    public boolean matches(String raw, String hash) {
        if (raw == null || hash == null) return false;
        return encoder.matches(raw, hash);
    }
}
