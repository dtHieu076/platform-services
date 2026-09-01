package com.workflowplatform.core.identityaccess.authentication.application.command;

import java.util.Objects;

/**
 * Command chứa dữ liệu yêu cầu làm mới phiên JWT.
 */
public record RefreshAuthenticationTokenCommand(String token) {

    public RefreshAuthenticationTokenCommand {
        Objects.requireNonNull(token, "token");
        token = token.trim();
        if (token.isEmpty()) {
            throw new IllegalArgumentException("token must not be blank");
        }
    }
}