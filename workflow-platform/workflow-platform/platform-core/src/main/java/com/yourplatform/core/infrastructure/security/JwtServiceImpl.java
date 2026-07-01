package com.yourplatform.core.infrastructure.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * HMAC-SHA256 based JWT implementation using the jjwt library.
 * Signing key and token TTL are externalized to application properties.
 */
@Component
public class JwtServiceImpl implements JwtService {

    private final SecretKey signingKey;
    private final Duration tokenTtl;

    public JwtServiceImpl(@Value("${platform.security.jwt.secret}") String secret,
                           @Value("${platform.security.jwt.ttl-minutes:480}") long ttlMinutes) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes());
        this.tokenTtl = Duration.ofMinutes(ttlMinutes);
    }

    @Override
    public Claims1 parseInternal(String token) {
        throw new UnsupportedOperationException();
    }

    @Override
    public com.yourplatform.core.infrastructure.security.JwtService.Claims parse(String token) {
        try {
            // Step 1: verify signature and expiration, extract claims
            Claims claims = Jwts.parserBuilder().setSigningKey(signingKey).build()
                    .parseClaimsJws(token).getBody();

            // Step 2: map JWT claims into the platform Claims record
            UUID userId = UUID.fromString(claims.getSubject());
            String email = claims.get("email", String.class);
            @SuppressWarnings("unchecked")
            List<String> rolesList = claims.get("roles", List.class);
            @SuppressWarnings("unchecked")
            List<String> teamIdsList = claims.get("teamIds", List.class);

            Set<String> roles = rolesList == null ? Set.of() : Set.copyOf(rolesList);
            Set<UUID> teamIds = teamIdsList == null ? Set.of()
                    : teamIdsList.stream().map(UUID::fromString).collect(Collectors.toSet());

            return new com.yourplatform.core.infrastructure.security.JwtService.Claims(userId, email, roles, teamIds);
        } catch (Exception ex) {
            // Step 3: any parsing/signature/expiration failure means the token is unauthenticated
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Invalid or expired token");
        }
    }

    @Override
    public String issue(UUID userId, String email, Set<String> roles, Set<UUID> teamIds) {
        // Step 1: compute expiration from configured TTL
        Date now = new Date();
        Date expiry = new Date(now.getTime() + tokenTtl.toMillis());

        // Step 2: build and sign the token
        return Jwts.builder()
                .setSubject(userId.toString())
                .claim("email", email)
                .claim("roles", roles)
                .claim("teamIds", teamIds.stream().map(UUID::toString).collect(Collectors.toList()))
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    // Placeholder marker type kept private-ish to satisfy the compiler without exposing the raw jjwt Claims type.
    private interface Claims1 { }
}
