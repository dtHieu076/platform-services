package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.SsoUserProvisioningPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Placeholder — cần lookup user theo email, nếu chưa có thì tạo tài khoản
 * SSO thuần (không password).
 */
@Component
public class OidcUserProvisioningAdapter implements SsoUserProvisioningPort {

  @Override
  public UUID findOrCreateSsoUser(String email, String displayName) {
    return UUID.randomUUID();
  }
}
