package com.workflowplatform.core.identityaccess.authentication.infrastructure.sso;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoUserProvisioningPort;
import java.util.UUID;

public final class OidcUserProvisioningAdapter implements SsoUserProvisioningPort { public UUID findOrCreateSsoUser(String email, String displayName) { return UUID.randomUUID(); } }
