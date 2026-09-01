package com.workflowplatform.core.identityaccess.authentication.domain.policy;

public final class SsoAutoProvisioningPolicy {
    public void validateProvisioningEmail(String email) { if (email == null || email.isBlank()) throw new IllegalArgumentException("SSO_EMAIL_REQUIRED"); }
}
