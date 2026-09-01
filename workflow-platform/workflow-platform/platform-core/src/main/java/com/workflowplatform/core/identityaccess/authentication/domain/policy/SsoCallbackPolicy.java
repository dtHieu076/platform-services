package com.workflowplatform.core.identityaccess.authentication.domain.policy;

public final class SsoCallbackPolicy {
    public void validateState(boolean stateExists, boolean stateExpired) { if (!stateExists) throw new IllegalStateException("SSO_STATE_NOT_FOUND"); if (stateExpired) throw new IllegalStateException("SSO_STATE_EXPIRED"); }
}
