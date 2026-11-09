package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.workflowplatform.core.identityaccess.authentication.integration.port.GoogleTokenVerifierPort;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GoogleTokenVerifierAdapter implements GoogleTokenVerifierPort {

    private final GoogleIdTokenVerifier verifier;

    @Override
    public GoogleUserInfo verify(String idToken) {
        try {
            GoogleIdToken token = verifier.verify(idToken);
            if (token == null) {
                throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "INVALID_GOOGLE_TOKEN");
            }

            GoogleIdToken.Payload payload = token.getPayload();
            String email = payload.getEmail();
            boolean emailVerified = Boolean.parseBoolean(String.valueOf(payload.getEmailVerified()));
            String name = (String) payload.get("name");

            return new GoogleUserInfo(email, name, emailVerified);
        } catch (Exception e) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "INVALID_GOOGLE_TOKEN");
        }
    }
}