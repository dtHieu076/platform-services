package com.workflowplatform.core.shared.application.workflowengine.result;

import java.util.List;

public record WorkflowTopology(List<Node> nodes) {
    public WorkflowTopology {
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
    }

    public record Node(String id, String role, String address) {
    }
}
