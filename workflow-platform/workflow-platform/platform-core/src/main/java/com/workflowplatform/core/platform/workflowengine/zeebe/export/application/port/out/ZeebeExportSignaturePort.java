package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out;

public interface ZeebeExportSignaturePort {
    boolean verify(String payload, String signature);
}
