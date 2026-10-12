package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

public interface SignaturePort {

  boolean verify(String payload, String signature);
}
