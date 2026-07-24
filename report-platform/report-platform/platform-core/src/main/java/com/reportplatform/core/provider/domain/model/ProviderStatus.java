package com.reportplatform.core.provider.domain.model;

public enum ProviderStatus {
    ACTIVE,
    INACTIVE;

    public boolean canAuthenticate() { return this == ACTIVE; }
}
