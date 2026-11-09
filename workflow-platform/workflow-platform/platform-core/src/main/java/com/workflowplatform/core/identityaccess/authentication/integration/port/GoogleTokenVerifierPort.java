package com.workflowplatform.core.identityaccess.authentication.integration.port;

public interface GoogleTokenVerifierPort {

    GoogleUserInfo verify(String idToken);

    record GoogleUserInfo(String email, String name, boolean emailVerified) {
    }
}