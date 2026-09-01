package com.workflowplatform.core.identityaccess.authentication.application.command;

public record LocalLoginCommand(
        String email,
        String password,
        String ipAddress, String userAgent) {
}
