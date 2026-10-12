package com.workflowplatform.core.processinstance.service.impl;

import com.workflowplatform.core.processinstance.dto.request.AppendTimelineEventRequest;
import com.workflowplatform.core.processinstance.dto.request.GetProcessInstanceTimelineRequest;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceTimelineResponse;
import com.workflowplatform.core.processinstance.dto.response.TimelineEventResponse;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceTimelineEventEntity;
import com.workflowplatform.core.processinstance.mapper.ProcessInstanceMapper;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceTimelineEventRepository;
import com.workflowplatform.core.processinstance.service.ProcessInstanceTimelineService;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProcessInstanceTimelineServiceImpl implements ProcessInstanceTimelineService {

  private final ProcessInstanceTimelineEventRepository repository;

  // ============================================================
  // APPEND (cross-module: job, incident, usertask)
  // ============================================================

  @Override
  public UUID append(AppendTimelineEventRequest request) {
    Objects.requireNonNull(request, "request");

    // Idempotent cho Zeebe replay: nếu position đã tồn tại → skip.
    if (request.zeebePosition() != null
        && repository.existsByProcessInstanceIdAndZeebePosition(
            request.processInstanceId(), request.zeebePosition())) {
      return null;
    }

    ProcessInstanceTimelineEventEntity entity = toEntity(request);
    return repository.save(entity).getId();
  }

  // ============================================================
  // QUERY
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public ProcessInstanceTimelineResponse query(
      UUID environmentId, UUID instanceId, GetProcessInstanceTimelineRequest request) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(instanceId, "instanceId");
    Objects.requireNonNull(request, "request");

    Sort sort =
        Sort.by(Sort.Direction.ASC, "occurredAt")
            .and(Sort.by(Sort.Direction.ASC, "createdAt"))
            .and(Sort.by(Sort.Direction.ASC, "id"));

    PageRequest pageRequest = PageRequest.of(request.safePage() - 1, request.safePageSize(), sort);

    Specification<ProcessInstanceTimelineEventEntity> spec =
        buildSpec(environmentId, instanceId, request);

    Page<ProcessInstanceTimelineEventEntity> page = repository.findAll(spec, pageRequest);

    List<TimelineEventResponse> items =
        page.getContent().stream().map(ProcessInstanceMapper::toTimelineEventResponse).toList();

    return ProcessInstanceMapper.toTimeline(
        instanceId, items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // PRIVATE HELPERS
  // ============================================================

  private ProcessInstanceTimelineEventEntity toEntity(AppendTimelineEventRequest c) {
    ProcessInstanceTimelineEventEntity e = new ProcessInstanceTimelineEventEntity();
    e.setId(UUID.randomUUID());
    e.setProcessInstanceId(c.processInstanceId());
    e.setEnvironmentId(c.environmentId());
    e.setOccurredAt(c.occurredAt());
    e.setZeebePosition(c.zeebePosition());
    e.setEventType(c.eventType().name());
    e.setSource(c.source().name());
    e.setActorType(c.actorType());
    e.setActorId(c.actorId());
    e.setWorkerInstanceId(c.workerInstanceId());
    e.setWorkerServiceId(c.workerServiceId());
    e.setWorkerServiceName(c.workerServiceName());
    e.setElementId(c.elementId());
    e.setElementName(c.elementName());
    e.setElementInstanceKey(c.elementInstanceKey());
    e.setJobKey(c.jobKey());
    e.setTopicName(c.topicName());
    e.setVariablesReceived(c.variablesReceived());
    e.setVariablesEmitted(c.variablesEmitted());
    e.setErrorCode(c.errorCode());
    e.setErrorMessage(c.errorMessage());
    e.setDurationMs(c.durationMs());
    e.setCorrelationId(c.correlationId());
    e.setRequestId(c.requestId());
    e.setMetadata(c.metadata());
    return e;
  }

  private Specification<ProcessInstanceTimelineEventEntity> buildSpec(
      UUID environmentId, UUID instanceId, GetProcessInstanceTimelineRequest request) {

    return (root, cq, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      predicates.add(cb.equal(root.get("processInstanceId"), instanceId));
      predicates.add(cb.equal(root.get("environmentId"), environmentId));

      if (request.from() != null) {
        predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), request.from()));
      }
      if (request.to() != null) {
        predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), request.to()));
      }
      if (!request.eventTypes().isEmpty()) {
        predicates.add(root.get("eventType").in(request.eventTypes()));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
