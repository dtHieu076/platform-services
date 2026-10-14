package com.workflowplatform.core.inboundwebhook.integration.adapter;

import com.workflowplatform.core.inboundwebhook.integration.port.SignatureVerifierPort;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Registry inject tất cả SignatureVerifierPort implementations. Chọn theo provider() của endpoint.
 * Thêm provider mới = thêm 1 adapter.
 */
@Component
public class SignatureVerifierRegistry {

  private final Map<String, SignatureVerifierPort> verifiers;

  public SignatureVerifierRegistry(List<SignatureVerifierPort> all) {
    Map<String, SignatureVerifierPort> map = new HashMap<>();
    for (SignatureVerifierPort v : all) {
      map.put(v.provider().toLowerCase(), v);
    }
    this.verifiers = Map.copyOf(map);
  }

  public SignatureVerifierPort resolve(String provider) {
    SignatureVerifierPort v = verifiers.get(provider == null ? "" : provider.toLowerCase());
    if (v == null) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Unsupported webhook provider: " + provider);
    }
    return v;
  }
}
