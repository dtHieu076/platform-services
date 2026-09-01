package com.workflowplatform.core.identityaccess.authentication.application.command;

import java.util.Objects;

/**
 * Command chứa dữ liệu yêu cầu đăng xuất và thu hồi phiên.
 */
public record LogoutCommand(String token) {

    public LogoutCommand {
        Objects.requireNonNull(token, "token");
        token = token.trim();
        if (token.isEmpty()) {
            throw new IllegalArgumentException("token must not be blank");
        }
    }
}