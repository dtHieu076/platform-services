package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.integration.port.JwtPort;
import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import com.workflowplatform.core.shared.port.ClockPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtAdapter implements JwtPort {

    private final JwtService jwtService;
    private final ClockPort clock;
    private final AuthenticationSessionProperties properties;

    @Override
    public IssuedToken issueAccess(
            UUID userId,
            String email,
            Set<String> roles,
            Set<UUID> teamIds,
            UUID sessionFamilyId,
            UUID organizationId) {

        Map<String, Object> claims = new HashMap<>();
        claims.put("email", email);
        claims.put("roles", roles == null ? List.of() : roles.stream().sorted().toList());
        claims.put(
                "teamIds",
                teamIds == null ? List.of() : teamIds.stream().map(UUID::toString).sorted().toList());
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("sid", sessionFamilyId.toString());
        if (organizationId != null) {
            claims.put("org", organizationId.toString());
        }

        String token = jwtService.issueToken(userId.toString(), claims, properties.accessTokenTtl());
        return new IssuedToken(token, clock.now().plus(properties.accessTokenTtl()));
    }

    @Override
    public Optional<ParsedToken> parse(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            String normalized = token.trim();
            Map<String, Object> claims = jwtService.parseClaims(normalized);
            String subject = jwtService.subject(normalized);
            if (subject == null || subject.isBlank()) {
                return Optional.empty();
            }
            Instant expiresAt = expiration(claims.get("exp"));
            if (expiresAt == null) {
                return Optional.empty();
            }

            UUID organizationId = null;
            Object rawOrg = claims.get("org");
            if (rawOrg != null) {
                try {
                    organizationId = UUID.fromString(String.valueOf(rawOrg).trim());
                } catch (IllegalArgumentException ignored) {
                    organizationId = null;
                }
            }

            return Optional.of(
                    new ParsedToken(
                            UUID.fromString(subject.trim()),
                            nullableText(claims.get("email")),
                            nullableText(claims.get("jti")),
                            expiresAt,
                            organizationId));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    @Override
    public String hash(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("TOKEN_REQUIRED");
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.trim().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("TOKEN_HASH_FAILED", e);
        }
    }

    private Instant expiration(Object value) {
        if (value instanceof Date date) {
            return date.toInstant();
        }
        if (value instanceof Number n) {
            return Instant.ofEpochSecond(n.longValue());
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Instant.ofEpochSecond(Long.parseLong(s.trim()));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String nullableText(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}