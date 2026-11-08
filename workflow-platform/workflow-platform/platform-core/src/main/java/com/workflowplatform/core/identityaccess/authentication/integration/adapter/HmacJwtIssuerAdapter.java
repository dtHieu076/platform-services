package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.integration.JwtIssuerPort;
import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HmacJwtIssuerAdapter implements JwtIssuerPort {

    private final JwtService jwt;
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

        String token = jwt.issueToken(userId.toString(), claims, properties.accessTokenTtl());
        return new IssuedToken(token, clock.now().plus(properties.accessTokenTtl()));
    }
}