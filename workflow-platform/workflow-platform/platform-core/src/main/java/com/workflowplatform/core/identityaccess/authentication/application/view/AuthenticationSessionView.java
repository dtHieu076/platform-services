package com.workflowplatform.core.identityaccess.authentication.application.view;
import java.time.Instant; import java.util.Set; import java.util.UUID;
public record AuthenticationSessionView(String accessToken,Instant accessTokenExpiresAt,String rawRefreshToken,Instant refreshTokenExpiresAt,UUID userId,String email,String displayName,Set<String> roles,Set<UUID> teamIds,boolean mustChangePassword) {}
