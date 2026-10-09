package com.workflowplatform.core.incident.infrastructure.persistence.adapter;

import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.application.query.*;
import com.workflowplatform.core.incident.application.view.*;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaIncidentQueryAdapter implements IncidentQueryPort {

  private final IncidentSpringDataRepository repo;
  private final IncidentCommentQueryPort comments;
  private final ProcessDefinitionLookupPort definitions;
  private final TopicLookupPort topics;
  private final JobLookupPort jobs;
  private final IdentityLookupPort identities;
  private final ProcessInstanceLookupPort processInstances;

  public IncidentPageView list(ListIncidentsQuery q) {
    var page =
        repo.findAll(
            PageRequest.of(
                Math.max(0, q.page() - 1), q.pageSize() <= 0 ? 20 : Math.min(q.pageSize(), 100)));
    var items =
        page.stream()
            .filter(
                e ->
                    processInstances.belongsToEnvironment(
                        e.getProcessInstanceId(), q.environmentId()))
            .map(
                e ->
                    new IncidentListItemView(
                        e.getId(),
                        e.getZeebeIncidentKey(),
                        e.getProcessInstanceId(),
                        null,
                        e.getProcessDefinitionId() == null
                            ? null
                            : definitions.processName(e.getProcessDefinitionId()),
                        e.getTopicId() == null ? null : topics.topicName(e.getTopicId()),
                        null,
                        e.getIncidentType(),
                        e.getIncidentMessage(),
                        e.getStatus(),
                        e.getRetryAttempts(),
                        e.getLastRetryAt(),
                        e.getResolvedAt(),
                        e.getResolvedBy() == null
                            ? null
                            : identities.displayName(e.getResolvedBy()),
                        e.getResolutionNote(),
                        e.getCreatedAt()))
            .toList();
    return new IncidentPageView(items, page.getTotalElements(), q.page(), q.pageSize());
  }

  public IncidentDetailView detail(GetIncidentByIdQuery q) {
    var e =
        repo.findById(q.incidentId())
            .filter(
                x ->
                    processInstances.belongsToEnvironment(
                        x.getProcessInstanceId(), q.environmentId()))
            .orElseThrow();
    return new IncidentDetailView(
        e.getId(),
        e.getZeebeIncidentKey(),
        e.getProcessInstanceId(),
        null,
        e.getTopicId() == null ? null : topics.topicName(e.getTopicId()),
        e.getElementInstanceKey(),
        e.getElementId(),
        null,
        e.getIncidentType(),
        e.getIncidentMessage(),
        e.getStatus(),
        e.getRetryAttempts(),
        e.getLastRetryAt(),
        e.getResolvedAt(),
        e.getResolvedBy() == null ? null : identities.displayName(e.getResolvedBy()),
        e.getResolutionNote(),
        comments.list(new ListIncidentCommentsQuery(q.environmentId(), q.incidentId())),
        e.getJobId() == null ? null : jobs.relatedJob(e.getJobId()),
        e.getCreatedAt());
  }

  public List<IncidentLookupView> lookup(LookupIncidentsQuery q) {
    return repo.findAll(PageRequest.of(0, Math.max(1, Math.min(q.limit(), 50)))).stream()
        .filter(
            e -> processInstances.belongsToEnvironment(e.getProcessInstanceId(), q.environmentId()))
        .map(
            e ->
                new IncidentLookupView(
                    e.getId(), e.getIncidentType(), e.getStatus(), e.getCreatedAt()))
        .toList();
  }

  public int countMatching(ListIncidentsQuery q) {
    return (int) repo.count();
  }
}
