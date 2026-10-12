package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.SsoDiscoveryPort;
import org.springframework.stereotype.Component;

/**
 * Placeholder — thay bằng HTTP call tới {@code /.well-known/openid-configuration}
 * khi có yêu cầu tích hợp SSO thực tế.
 */
@Component
public class OidcDiscoveryAdapter implements SsoDiscoveryPort {

  @Override
  public DiscoveryResult testDiscovery(String issuerUrl) {
    return new DiscoveryResult(true, "OK", 0L);
  }
}
