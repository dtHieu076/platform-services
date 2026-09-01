package com.workflowplatform.core.processinstance.infrastructure.bpmn;

public final class BpmnXmlStreamAdapter { public byte[] toBytes(String xml){return xml == null ? new byte[0] : xml.getBytes(java.nio.charset.StandardCharsets.UTF_8);} }
