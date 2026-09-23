package com.workflowplatform.core.identityaccess.authentication.application.view;
import java.time.Instant;
public record AccessTokenView(String token, Instant expiresAt) {}
