package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.repository.RefreshTokenSessionRepository;
import com.workflowplatform.core.identityaccess.user.integration.port.UserSecurityPort;
import com.workflowplatform.core.shared.port.ClockPort;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UserSecurityAdapter implements UserSecurityPort {

    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SPECIAL = "!@#$%^&*()-_=+";
    private static final String ALL = UPPER + LOWER + DIGITS + SPECIAL;
    private static final String SESSION_REVOKE_REASON = "bulk-user-revoke";

    private final PasswordEncoder encoder;
    private final RefreshTokenSessionRepository refreshTokens;
    private final ClockPort clock;
    private final SecureRandom random = new SecureRandom();

    public UserSecurityAdapter(
            PasswordEncoder encoder,
            RefreshTokenSessionRepository refreshTokens,
            ClockPort clock) {
        this.encoder = Objects.requireNonNull(encoder, "encoder");
        this.refreshTokens = Objects.requireNonNull(refreshTokens, "refreshTokens");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public String hashPassword(String rawPassword) {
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
        List<Character> chars = new ArrayList<>(16);
        chars.add(UPPER.charAt(random.nextInt(UPPER.length())));
        chars.add(LOWER.charAt(random.nextInt(LOWER.length())));
        chars.add(DIGITS.charAt(random.nextInt(DIGITS.length())));
        chars.add(SPECIAL.charAt(random.nextInt(SPECIAL.length())));
        for (int i = 4; i < 16; i++) {
            chars.add(ALL.charAt(random.nextInt(ALL.length())));
        }
        Collections.shuffle(chars, random);
        StringBuilder sb = new StringBuilder(16);
        for (char c : chars) {
            sb.append(c);
        }
        return sb.toString();
    }

    @Override
    public void invalidateAllSessions(UUID userId) {
        if (userId == null) {
            return;
        }
        Instant now = clock.now();
        refreshTokens.revokeAllByUserId(userId, now, SESSION_REVOKE_REASON);
    }
}