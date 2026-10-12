package com.workflowplatform.core.identityaccess.authentication.integration;

public interface PkceGeneratorPort {

  PkcePair generate();

  record PkcePair(String verifier, String challenge) {}
}
