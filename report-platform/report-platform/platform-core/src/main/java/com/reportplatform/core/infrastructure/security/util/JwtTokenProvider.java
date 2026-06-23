package com.reportplatform.core.infrastructure.security.util;

import com.reportplatform.core.admin.AdminUserEntity;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Component
public class JwtTokenProvider {

    @Value("${app.security.jwt.secret:default-secret-key-must-be-at-least-32-bytes-long}")
    private String jwtSecret;

    @Value("${app.security.jwt.expiration-ms:3600000}")
    private long jwtExpirationMs;

    public String generateToken(AdminUserEntity admin) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationMs);
        Key key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));

        return Jwts.builder()
                .setSubject(admin.getUsername())
                .claim("role", admin.getRole().name())
                .claim("id", admin.getId().toString())
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }
}
