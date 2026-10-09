package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.DiffProcessDefinitionVersionsUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.query.DiffProcessDefinitionVersionsQuery;
import com.workflowplatform.core.processdefinition.application.view.VersionDiffView;
import com.workflowplatform.core.processdefinition.domain.policy.BpmnDiffPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public final class DiffProcessDefinitionVersionsHandler
    implements DiffProcessDefinitionVersionsUseCase {
  private final ProcessDefinitionVersionRepositoryPort versions;
  private final BpmnDiffPort diff;
  private final BpmnDiffPolicy policy;

  public VersionDiffView execute(DiffProcessDefinitionVersionsQuery input) {
    policy.validateComparable(input.fromVersion(), input.toVersion());
    var from =
        versions
            .findByDefinitionIdAndVersion(input.processDefinitionId(), input.fromVersion())
            .orElseThrow();
    var to =
        versions
            .findByDefinitionIdAndVersion(input.processDefinitionId(), input.toVersion())
            .orElseThrow();
    return diff.diff(
        input.fromVersion(),
        from.bpmnContent().value(),
        input.toVersion(),
        to.bpmnContent().value());
  }
}
