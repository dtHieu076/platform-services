package com.workflowplatform.core.processinstance.application.port.out;

import java.util.*;

public interface ProcessDefinitionLookupPort {
    DefinitionInfo requireActiveByProcessKey(UUID environmentId, String processKey);
    record DefinitionInfo(UUID processDefinitionId, String processKey, String processName, int latestVersion, boolean active) {}
}
