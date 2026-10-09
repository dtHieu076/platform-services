package com.workflowplatform.core.processdefinition.infrastructure.bpmn;

import com.workflowplatform.core.processdefinition.application.port.out.BpmnDiffPort;
import com.workflowplatform.core.processdefinition.application.view.VersionDiffView;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class XmlBpmnDiffAdapter implements BpmnDiffPort {
  public VersionDiffView diff(
      int fromVersion, String fromBpmnContent, int toVersion, String toBpmnContent) {
    return new VersionDiffView(fromVersion, toVersion, List.of(), List.of(), List.of(), List.of());
  }
}
