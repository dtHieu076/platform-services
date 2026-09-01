package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request;

public record LocalLoginRequest(
        String email,
        String password) {
}