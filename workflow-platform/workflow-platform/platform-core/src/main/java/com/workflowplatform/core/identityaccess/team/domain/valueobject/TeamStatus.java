package com.workflowplatform.core.identityaccess.team.domain.valueobject;

public enum TeamStatus {
    ACTIVE,
    DELETED;

    public boolean isDeleted() {
        return this == DELETED;
    }
}
