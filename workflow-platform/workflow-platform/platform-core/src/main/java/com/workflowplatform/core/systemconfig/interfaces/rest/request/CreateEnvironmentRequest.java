package com.workflowplatform.core.systemconfig.interfaces.rest.request;

public record CreateEnvironmentRequest(
    String name, String displayName, String description, Boolean isProduction) {}
