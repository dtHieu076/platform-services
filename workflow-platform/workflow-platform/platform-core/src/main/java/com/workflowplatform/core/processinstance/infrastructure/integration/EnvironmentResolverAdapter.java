package com.workflowplatform.core.processinstance.infrastructure.integration;

import com.workflowplatform.core.processinstance.application.port.out.EnvironmentResolverPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EnvironmentResolverAdapter implements EnvironmentResolverPort {

  public UUID resolve(String environment) {
    return UUID.nameUUIDFromBytes((environment == null ? "default" : environment).getBytes());
  }
}
