package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.dto.response.VersionDiffResponse;
import com.workflowplatform.core.processdefinition.integration.BpmnDiffPort;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class XmlBpmnDiffAdapter implements BpmnDiffPort {

  @Override
  public VersionDiffResponse diff(
      int fromVersion, String fromBpmnContent, int toVersion, String toBpmnContent) {
    // Code cũ giữ nguyên placeholder — chưa implement diff thật
    return new VersionDiffResponse(
        fromVersion, toVersion, List.of(), List.of(), List.of(), List.of());
  }
}
