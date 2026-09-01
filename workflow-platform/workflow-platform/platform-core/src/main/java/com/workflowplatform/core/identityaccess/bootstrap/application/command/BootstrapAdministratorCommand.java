package com.workflowplatform.core.identityaccess.bootstrap.application.command;

import java.util.Objects;

public record BootstrapAdministratorCommand(
        String email,
        String configuredPassword,
        String displayName) {

    public BootstrapAdministratorCommand {
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(configuredPassword, "configuredPassword");
        Objects.requireNonNull(displayName, "displayName");

        if (email.isBlank()) {
            throw new IllegalArgumentException("email must not be blank");
        }

        if (configuredPassword.isBlank()) {
            throw new IllegalArgumentException("configuredPassword must not be blank");
        }

        if (displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
    }
}
