package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy;

public final class ZeebeExportSignaturePolicy {
    public void requireValid(boolean valid) {
        if (!valid) {
            throw new IllegalArgumentException("ZEEBE_EXPORT_SIGNATURE_INVALID");
        }
    }
}
