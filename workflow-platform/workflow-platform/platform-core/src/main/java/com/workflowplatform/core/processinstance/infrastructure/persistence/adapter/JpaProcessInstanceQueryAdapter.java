package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.query.*;
import com.workflowplatform.core.processinstance.application.view.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import org.springframework.data.domain.PageRequest;
import java.util.*;

public final class JpaProcessInstanceQueryAdapter implements ProcessInstanceQueryPort {
  private final ProcessInstanceSpringDataRepository repo; private final IncidentQueryPort incidents; private final JobQueryPort jobs;
  public JpaProcessInstanceQueryAdapter(ProcessInstanceSpringDataRepository repo, IncidentQueryPort incidents, JobQueryPort jobs){this.repo=repo;this.incidents=incidents;this.jobs=jobs;}
  public ProcessInstancePageView list(ListProcessInstancesQuery q){var page=repo.findAll(PageRequest.of(Math.max(q.page(),1)-1, q.pageSize()<=0?20:Math.min(q.pageSize(),100))); var items=page.stream().map(e -> new ProcessInstanceListItemView(e.getId(), e.getZeebeProcessInstanceKey(), e.getProcessDefinitionId(), e.getProcessKey(), null, e.getProcessVersion(), e.getBusinessKey(), e.getStatus(), e.getStartedByType(), null, (int)incidents.countOpenIncidents(e.getId()), e.getStartTime(), e.getEndTime())).toList(); return new ProcessInstancePageView(items,page.getTotalElements(),q.page(),q.pageSize());}
  public ProcessInstanceView get(GetProcessInstanceByIdQuery q){var e=repo.findByIdAndEnvironmentId(q.processInstanceId(), q.environmentId()).orElseThrow(); return new ProcessInstanceView(e.getId(),e.getZeebeProcessInstanceKey(),e.getProcessDefinitionId(),e.getProcessKey(),e.getProcessVersion(),e.getBusinessKey(),e.getStatus(),e.getStartedByType(),e.getStartTime(),e.getEndTime());}
  public ProcessInstanceDetailView detail(GetProcessInstanceDetailQuery q){var e=repo.findByIdAndEnvironmentId(q.processInstanceId(), q.environmentId()).orElseThrow(); return new ProcessInstanceDetailView(e.getId(),e.getZeebeProcessInstanceKey(),e.getProcessDefinitionId(),e.getProcessKey(),null,e.getProcessVersion(),e.getBusinessKey(),e.getStatus(),e.getStartedByType(),null,e.getStartTime(),e.getEndTime(),e.getTerminateReason(),List.of(),List.of(),jobs.activeJobs(e.getId()),incidents.openIncidents(e.getId()));}
  public ProcessInstanceSummaryView summary(GetProcessInstanceSummaryQuery q){var e=repo.findByIdAndEnvironmentId(q.processInstanceId(), q.environmentId()).orElseThrow(); return new ProcessInstanceSummaryView(e.getId(),e.getStatus(),0,(int)incidents.countOpenIncidents(e.getId()),e.getEndTime());}
  public List<ProcessInstanceView> lookup(LookupProcessInstancesQuery q){return repo.findAll(PageRequest.of(0, Math.max(1,Math.min(q.limit(),50)))).stream().map(e -> new ProcessInstanceView(e.getId(),e.getZeebeProcessInstanceKey(),e.getProcessDefinitionId(),e.getProcessKey(),e.getProcessVersion(),e.getBusinessKey(),e.getStatus(),e.getStartedByType(),e.getStartTime(),e.getEndTime())).toList();}
}
