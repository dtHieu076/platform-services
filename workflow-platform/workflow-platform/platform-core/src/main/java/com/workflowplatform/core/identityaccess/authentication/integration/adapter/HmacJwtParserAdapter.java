package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.JwtParserPort;
import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HmacJwtParserAdapter implements JwtParserPort {

    private final JwtService jwtService;

    @Override
    public Optional<ParsedToken> parse(String token) {
        if (token == null || token.isBlank())
            return Optional.empty();
        try {
            String normalized = token.trim();
            Map<String, Object> claims = jwtService.parseClaims(normalized);
            String subject = jwtService.subject(normalized);
            if (subject == null || subject.isBlank())
                return Optional.empty();
            Instant expiresAt = expiration(claims.get("exp"));
            if (expiresAt == null)
                return Optional.empty();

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
        if (value instanceof Date date)
            return date.toInstant();
        if (value instanceof Number n)
            return Instant.ofEpochSecond(n.longValue());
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
        if (value == null)
            return null;
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}