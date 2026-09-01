package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject;

public record ZeebeRecordType(String value) {
    public ZeebeRecordType {
        value = value == null ? "" : value.trim();
    }
    public boolean commandLike() {
        return "COMMAND".equals(value) || "COMMAND_REJECTION".equals(value);
    }
}
