package com.workflowplatform.core.identityaccess.authentication.application.command;

public record CompleteSsoCallbackCommand(String code, String state, String redirectUri) {}
