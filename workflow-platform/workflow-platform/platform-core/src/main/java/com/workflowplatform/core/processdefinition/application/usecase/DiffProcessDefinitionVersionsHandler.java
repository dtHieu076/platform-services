package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.DiffProcessDefinitionVersionsUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.query.DiffProcessDefinitionVersionsQuery;
import com.workflowplatform.core.processdefinition.application.view.VersionDiffView;
import com.workflowplatform.core.processdefinition.domain.policy.BpmnDiffPolicy;

public final class DiffProcessDefinitionVersionsHandler implements DiffProcessDefinitionVersionsUseCase {
 private final ProcessDefinitionVersionRepositoryPort versions; private final BpmnDiffPort diff; private final BpmnDiffPolicy policy;
 public DiffProcessDefinitionVersionsHandler(ProcessDefinitionVersionRepositoryPort versions, BpmnDiffPort diff, BpmnDiffPolicy policy) { this.versions=versions; this.diff=diff; this.policy=policy; }
 public VersionDiffView execute(DiffProcessDefinitionVersionsQuery input) { policy.validateComparable(input.fromVersion(), input.toVersion()); var from=versions.findByDefinitionIdAndVersion(input.processDefinitionId(), input.fromVersion()).orElseThrow(); var to=versions.findByDefinitionIdAndVersion(input.processDefinitionId(), input.toVersion()).orElseThrow(); return diff.diff(input.fromVersion(), from.bpmnContent().value(), input.toVersion(), to.bpmnContent().value()); }
}
