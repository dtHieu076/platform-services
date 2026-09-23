package com.workflowplatform.core.identityaccess.authentication.infrastructure.security.password;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationCredentialPort;
import java.util.Objects;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Adapter đối soát và tạo password hash bằng PasswordEncoder
 * được cấu hình tại tầng Platform Security.
 */
public final class BCryptAuthenticationCredentialAdapter
        implements AuthenticationCredentialPort {

    /**
     * BCrypt hash hợp lệ được tạo trước cho một giá trị không sử dụng
     * làm credential thực tế.
     *
     * <p>Hash cố định giúp nhánh tài khoản không tồn tại vẫn thực hiện
     * BCrypt match với cost tương đương phép đối soát thông thường.</p>
     */
    private static final String DUMMY_PASSWORD_HASH = "$2a$10$7EqJtq98hPqEX7fNZaFWoO5uXn0x8hV0bGq2Y8KXl2R2YuG1p5u6e";

    private final PasswordEncoder encoder;

    public BCryptAuthenticationCredentialAdapter(
            PasswordEncoder encoder) {
        this.encoder = Objects.requireNonNull(
                encoder,
                "encoder");
    }

    @Override
    public boolean matches(
            String rawPassword,
            String passwordHash) {
        if (rawPassword == null) {
            return false;
        }

        if (passwordHash == null || passwordHash.isBlank()) {
            return false;
        }

        return encoder.matches(rawPassword, passwordHash);
    }

    @Override
    public String hash(String rawPassword) {
        Objects.requireNonNull(rawPassword, "rawPassword");

        return encoder.encode(rawPassword);
    }

    @Override
    public void performDummyMatch(String rawPassword) {
        encoder.matches(
                rawPassword == null ? "" : rawPassword,
                DUMMY_PASSWORD_HASH);
    }
}