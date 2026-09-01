package com.workflowplatform.core.processdefinition.application.port.out;

import com.workflowplatform.core.processdefinition.application.view.VersionDiffView;

public interface BpmnDiffPort {
    VersionDiffView diff(int fromVersion, String fromBpmnContent, int toVersion, String toBpmnContent);
}
