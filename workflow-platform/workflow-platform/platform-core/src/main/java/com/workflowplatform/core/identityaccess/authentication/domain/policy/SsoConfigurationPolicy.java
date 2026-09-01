package com.workflowplatform.core.identityaccess.authentication.domain.policy;

public final class SsoConfigurationPolicy {
    public void validate(boolean testSucceeded, boolean confirmed) { if (!testSucceeded) throw new IllegalStateException("SSO_TEST_REQUIRED"); if (!confirmed) throw new IllegalStateException("SSO_CONFIRMATION_REQUIRED"); }
}
