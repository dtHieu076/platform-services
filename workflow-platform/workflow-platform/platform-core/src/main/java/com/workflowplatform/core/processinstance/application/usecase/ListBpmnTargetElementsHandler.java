package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.ListBpmnTargetElementsUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.query.ListBpmnTargetElementsQuery;
import com.workflowplatform.core.processinstance.application.view.BpmnTargetElementView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ListBpmnTargetElementsHandler implements ListBpmnTargetElementsUseCase {
  private final ProcessDefinitionBpmnPort bpmn;
  private final BpmnTargetElementParserPort parser;

  public List<BpmnTargetElementView> execute(ListBpmnTargetElementsQuery input) {
    return parser.parseTargets(bpmn.getBpmnXml(input.processInstanceId(), 1));
  }
}
