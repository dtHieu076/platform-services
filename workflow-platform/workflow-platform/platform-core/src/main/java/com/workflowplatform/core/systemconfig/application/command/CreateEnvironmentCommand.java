package com.workflowplatform.core.systemconfig.application.command;

public record CreateEnvironmentCommand(
        String name,
        String displayName,
        String description,
        boolean production
) {}