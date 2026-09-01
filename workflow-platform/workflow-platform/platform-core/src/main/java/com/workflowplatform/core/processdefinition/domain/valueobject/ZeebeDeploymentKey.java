package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ZeebeDeploymentKey(Long value) {

    public ZeebeDeploymentKey { 
        java.util.Objects.requireNonNull(value, "zeebeDeploymentKey"); 
        if(value<=0) 
            throw new IllegalArgumentException("zeebeDeploymentKey must be positive"); 
    }

    public static ZeebeDeploymentKey of(Long value) { 
        return new ZeebeDeploymentKey(value); 
    }
}
