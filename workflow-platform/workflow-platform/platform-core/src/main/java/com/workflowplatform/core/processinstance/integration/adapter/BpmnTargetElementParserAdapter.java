package com.workflowplatform.core.processinstance.integration.adapter;

import com.workflowplatform.core.processinstance.dto.response.BpmnTargetElementResponse;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Parse danh sách element có thể nhận token từ BPMN XML. Code cũ trả placeholder rỗng — giữ nguyên.
 */
@Component
public class BpmnTargetElementParserAdapter {

  public List<BpmnTargetElementResponse> parseTargets(String bpmnXml) {
    return List.of();
  }
}
