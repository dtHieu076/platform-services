package com.workflowplatform.core.infrastructure.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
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
    public com.workflowplatform.core.infrastructure.security.JwtService.Claims parse(String token) {
        try {
            // Step 1: Verify token signature and expiration, then extract claims payload using fully qualified name
            io.jsonwebtoken.Claims claims = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            // Step 2: Extract individual claims from the parsed JWT body
            UUID userId = UUID.fromString(claims.getSubject());
            String email = claims.get("email", String.class);
            
            // Step 3: Deserialize nested roles and team IDs arrays securely
            @SuppressWarnings("unchecked")
            List<String> rolesList = claims.get("roles", List.class);
            @SuppressWarnings("unchecked")
            List<String> teamIdsList = claims.get("teamIds", List.class);

            Set<String> roles = rolesList == null ? Set.of() : Set.copyOf(rolesList);
            Set<UUID> teamIds = teamIdsList == null ? Set.of()
                    : teamIdsList.stream().map(UUID::fromString).collect(Collectors.toSet());

            // Step 4: Map and return the validated JWT claims DTO
            return new com.workflowplatform.core.infrastructure.security.JwtService.Claims(userId, email, roles, teamIds);
        } catch (Exception ex) {
            // Step 5: Wrap validation/parsing failures into an unauthenticated exception
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Invalid or expired token");
        }
    }

    @Override
    public String issue(UUID userId, String email, Set<String> roles, Set<UUID> teamIds) {
        // Step 1: Calculate the token expiration date based on the configured TTL
        Date now = new Date();
        Date expiry = new Date(now.getTime() + tokenTtl.toMillis());

        // Step 2: Build and sign the compact JWT string containing core claims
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
}