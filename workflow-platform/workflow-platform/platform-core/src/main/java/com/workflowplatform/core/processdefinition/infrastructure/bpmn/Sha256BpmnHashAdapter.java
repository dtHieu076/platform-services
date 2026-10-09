package com.workflowplatform.core.processdefinition.infrastructure.bpmn;

import com.workflowplatform.core.processdefinition.application.port.out.BpmnHashPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Component;

@Component
public final class Sha256BpmnHashAdapter implements BpmnHashPort {
  public String sha256(String content) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
      return java.util.HexFormat.of().formatHex(digest);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
