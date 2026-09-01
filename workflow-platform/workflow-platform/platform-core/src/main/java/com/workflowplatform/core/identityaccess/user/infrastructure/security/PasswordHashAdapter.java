package com.workflowplatform.core.identityaccess.user.infrastructure.security;

import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHashPort;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Adapter cung cấp các thuật toán băm mật khẩu và sinh chuỗi mật khẩu tạm thời 16 ký tự an toàn.
 */
public final class PasswordHashAdapter implements PasswordHashPort {

    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SPECIAL = "!@#$%^&*()-_=+";
    private static final String ALL_CHARS = UPPER + LOWER + DIGITS + SPECIAL;

    private final PasswordEncoder encoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordHashAdapter(PasswordEncoder encoder) {
        this.encoder = Objects.requireNonNull(encoder, "encoder");
    }

    @Override
    public String hash(String rawPassword) {
        Objects.requireNonNull(rawPassword, "rawPassword");
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        if (rawPassword == null || passwordHash == null || passwordHash.isBlank()) {
            return false;
        }
        return encoder.matches(rawPassword, passwordHash);
    }

    @Override
    public String generateTemporaryPassword() {
        // Bảo đảm mật khẩu tạm thời luôn có ít nhất 1 chữ hoa, 1 chữ thường, 1 số, 1 ký tự đặc biệt
        List<Character> chars = new ArrayList<>(16);
        chars.add(UPPER.charAt(secureRandom.nextInt(UPPER.length())));
        chars.add(LOWER.charAt(secureRandom.nextInt(LOWER.length())));
        chars.add(DIGITS.charAt(secureRandom.nextInt(DIGITS.length())));
        chars.add(SPECIAL.charAt(secureRandom.nextInt(SPECIAL.length())));

        for (int i = 4; i < 16; i++) {
            chars.add(ALL_CHARS.charAt(secureRandom.nextInt(ALL_CHARS.length())));
        }

        Collections.shuffle(chars, secureRandom);

        StringBuilder password = new StringBuilder(16);
        for (char c : chars) {
            password.append(c);
        }
        return password.toString();
    }
}
