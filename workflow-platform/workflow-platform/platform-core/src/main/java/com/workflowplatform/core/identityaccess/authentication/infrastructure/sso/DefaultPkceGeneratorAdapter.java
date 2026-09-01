package com.workflowplatform.core.identityaccess.authentication.infrastructure.sso;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.PkceGeneratorPort;
import java.security.SecureRandom;
import java.util.Base64;

public final class DefaultPkceGeneratorAdapter implements PkceGeneratorPort {
    private final SecureRandom random = new SecureRandom();
    public PkcePair generate() { byte[] b=new byte[48]; random.nextBytes(b); String verifier=Base64.getUrlEncoder().withoutPadding().encodeToString(b); return new PkcePair(verifier, verifier); }
}
