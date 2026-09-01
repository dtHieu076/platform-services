package com.workflowplatform.core.identityaccess.authentication.domain.policy;

public final class SsoAuthorizePolicy {
    public void validateEnabled(boolean enabled) { if (!enabled) throw new IllegalStateException("SSO_DISABLED"); }
}
