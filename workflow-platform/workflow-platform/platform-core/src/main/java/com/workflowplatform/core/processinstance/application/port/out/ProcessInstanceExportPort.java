package com.workflowplatform.core.processinstance.application.port.out;

public interface ProcessInstanceExportPort {
    byte[] exportHistory(java.util.UUID processInstanceId);
}
