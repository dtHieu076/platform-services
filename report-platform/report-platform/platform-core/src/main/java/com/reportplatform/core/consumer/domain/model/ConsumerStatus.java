package com.reportplatform.core.consumer.domain.model;

public enum ConsumerStatus {
    ACTIVE,
    INACTIVE;

    public boolean canAuthenticate() { return this == ACTIVE; }
}
