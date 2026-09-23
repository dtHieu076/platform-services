package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response;
import java.time.Instant; import java.util.Set; import java.util.UUID;
public record AuthenticationSessionResponse(String accessToken,Instant accessTokenExpiresAt,UUID userId,String email,String displayName,Set<String> roles,Set<UUID> teamIds,boolean mustChangePassword) {}
