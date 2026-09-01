package com.workflowplatform.core.identityaccess.authentication.application.port.out;

public interface PkceGeneratorPort {
    PkcePair generate();
    record PkcePair(String verifier, String challenge) {}
}
