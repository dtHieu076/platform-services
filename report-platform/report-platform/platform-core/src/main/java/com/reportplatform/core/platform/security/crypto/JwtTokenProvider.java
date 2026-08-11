package com.reportplatform.core.platform.security.crypto;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Phát hành/giải mã JWT ở tầng platform (JJWT 0.12, không deprecated). */
@Component
public class JwtTokenProvider {
    public record Token(String value, Instant expiresAt) {}
    private final SecretKey key;
    private final Duration ttl;
    public JwtTokenProvider(
            @Value("${app.security.jwt.secret}") String secret,
            @Value("${app.security.jwt.ttl-minutes:60}") long ttlMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttl = Duration.ofMinutes(ttlMinutes);
    }
    public Token issueAdminToken(UUID adminId, String username, String role, UUID tenantId) {
        Instant now = Instant.now(), exp = now.plus(ttl);
        String jwt = Jwts.builder()
                .subject(adminId.toString())
                .claim("username", username).claim("role", role)
                .claim("tenantId", tenantId == null ? null : tenantId.toString())
                .issuedAt(Date.from(now)).expiration(Date.from(exp))
                .signWith(key).compact();
        return new Token(jwt, exp);
    }
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload();
    }
}
