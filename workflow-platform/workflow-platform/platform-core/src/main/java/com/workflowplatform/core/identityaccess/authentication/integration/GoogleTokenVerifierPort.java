package com.workflowplatform.core.identityaccess.authentication.integration;

public interface GoogleTokenVerifierPort {
    GoogleUserInfo verify(String idToken);

    record GoogleUserInfo(String email, String name, boolean emailVerified) {
    }
}