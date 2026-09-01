package com.workflowplatform.core.shared.application.workflowengine.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class WorkflowEngineCapabilities {
    private final Set<WorkflowEngineCapability> supported;

    private WorkflowEngineCapabilities(Set<WorkflowEngineCapability> supported) {
        this.supported = Collections.unmodifiableSet(EnumSet.copyOf(supported));
    }

    public static WorkflowEngineCapabilities of(Set<WorkflowEngineCapability> supported) {
        Objects.requireNonNull(supported, "supported");
        if (supported.isEmpty()) {
            return none();
        }
        return new WorkflowEngineCapabilities(EnumSet.copyOf(supported));
    }

    public static WorkflowEngineCapabilities of(WorkflowEngineCapability first,
                                                  WorkflowEngineCapability... remaining) {
        Objects.requireNonNull(first, "first");
        EnumSet<WorkflowEngineCapability> values = EnumSet.of(first);
        if (remaining != null) {
            for (WorkflowEngineCapability capability : remaining) {
                values.add(Objects.requireNonNull(capability, "capability"));
            }
        }
        return new WorkflowEngineCapabilities(values);
    }

    public static WorkflowEngineCapabilities none() {
        return new WorkflowEngineCapabilities(EnumSet.noneOf(WorkflowEngineCapability.class));
    }

    public boolean supports(WorkflowEngineCapability capability) {
        return supported.contains(Objects.requireNonNull(capability, "capability"));
    }

    public Set<WorkflowEngineCapability> supported() {
        return supported;
    }
}
