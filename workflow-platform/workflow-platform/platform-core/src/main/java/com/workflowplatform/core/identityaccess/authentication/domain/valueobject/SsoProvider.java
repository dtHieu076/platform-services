package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

public enum SsoProvider {
    OIDC;
    public static SsoProvider from(String value) {
        if (value == null || value.isBlank()) return OIDC;
        return SsoProvider.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
    }
}
