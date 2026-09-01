package com.workflowplatform.core.systemconfig.domain.policy;

import com.workflowplatform.core.systemconfig.domain.valueobject.EnvironmentName;

public final class EnvironmentPolicy {
    public void validateName(String name) {
        new EnvironmentName(name);
    }
}
