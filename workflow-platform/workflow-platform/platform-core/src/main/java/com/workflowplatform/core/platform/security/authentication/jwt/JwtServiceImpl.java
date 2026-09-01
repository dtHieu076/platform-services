package com.workflowplatform.core.platform.security.authentication.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;

public class JwtServiceImpl implements JwtService {

    private final SecretKey key;

    public JwtServiceImpl(@Value("${platform.security.jwt.secret:change-me-change-me-change-me-change-me}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String issueToken(String subject, Map<String, Object> claims, Duration ttl) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(ttl == null ? Duration.ofHours(1) : ttl);

        return Jwts.builder()
                .setSubject(subject)
                .addClaims(claims == null ? Map.of() : new HashMap<>(claims))
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }

    @Override
    public Map<String, Object> parseClaims(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
        return new HashMap<>(claims);
    }

    @Override
    public String subject(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }
}