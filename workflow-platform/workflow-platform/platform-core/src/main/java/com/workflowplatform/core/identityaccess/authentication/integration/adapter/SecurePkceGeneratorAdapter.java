package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.PkceGeneratorPort;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;

@Component
public class SecurePkceGeneratorAdapter implements PkceGeneratorPort {

  private final SecureRandom random = new SecureRandom();

  @Override
  public PkcePair generate() {
    byte[] bytes = new byte[48];
    random.nextBytes(bytes);
    String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    return new PkcePair(verifier, verifier);
  }
}
