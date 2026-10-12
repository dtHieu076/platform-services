package com.workflowplatform.core.auditlog.service.impl;

import com.workflowplatform.core.auditlog.dto.request.ExportAuditLogsRequest;
import com.workflowplatform.core.auditlog.dto.request.ListAuditLogsRequest;
import com.workflowplatform.core.auditlog.dto.response.AuditLogDetailResponse;
import com.workflowplatform.core.auditlog.dto.response.AuditLogExportResponse;
import com.workflowplatform.core.auditlog.dto.response.AuditLogPageResponse;
import com.workflowplatform.core.auditlog.dto.response.AuditLogResponse;
import com.workflowplatform.core.auditlog.entity.AuditLogEntity;
import com.workflowplatform.core.auditlog.mapper.AuditLogMapper;
import com.workflowplatform.core.auditlog.repository.AuditLogRepository;
import com.workflowplatform.core.auditlog.service.AuditLogQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.criteria.Predicate;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogQueryServiceImpl implements AuditLogQueryService {

  private static final String CSV_HEADER =
      "id,createdAt,actorType,actorUserId,actorServiceId,actorName,action,"
          + "resourceType,resourceId,resourceName,ipAddress,requestId,reason\n";

  private static final int MAX_EXPORT_ROWS = 100_000;

  private final AuditLogRepository repo;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public AuditLogPageResponse list(UUID environmentId, ListAuditLogsRequest request) {
    var pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            Sort.by(Sort.Direction.DESC, "createdAt"));

    var page = repo.findAll(spec(environmentId, request), pageable);

    List<AuditLogResponse> items =
        page.getContent().stream()
            .map(AuditLogMapper::toDetail)
            .map(AuditLogMapper::toListItem)
            .toList();

    return new AuditLogPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 2. DETAIL
  // ============================================================

  @Override
  public AuditLogDetailResponse getDetail(UUID environmentId, UUID auditLogId) {
    return repo.findById(auditLogId)
        .filter(e -> environmentId == null || environmentId.equals(e.getEnvironmentId()))
        .map(AuditLogMapper::toDetail)
        .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Audit log not found"));
  }

  // ============================================================
  // 3. EXPORT CSV
  // ============================================================

  @Override
  public AuditLogExportResponse export(UUID environmentId, ExportAuditLogsRequest request) {
    ListAuditLogsRequest listRequest =
        new ListAuditLogsRequest(
            1,
            MAX_EXPORT_ROWS,
            request.actorUserId(),
            request.action(),
            request.resourceType(),
            request.createdAfter(),
            request.createdBefore(),
            request.resourceType());

    var pageable = PageRequest.of(0, MAX_EXPORT_ROWS, Sort.by(Sort.Direction.DESC, "createdAt"));

    List<AuditLogEntity> rows =
        repo.findAll(spec(environmentId, listRequest), pageable).getContent();

    StringBuilder csv = new StringBuilder("\uFEFF").append(CSV_HEADER);

    for (AuditLogEntity r : rows) {
      csv.append(escape(r.getId()))
          .append(',')
          .append(
              escape(
                  r.getCreatedAt() == null
                      ? null
                      : DateTimeFormatter.ISO_INSTANT.format(r.getCreatedAt())))
          .append(',')
          .append(escape(r.getActorType()))
          .append(',')
          .append(escape(r.getActorUserId()))
          .append(',')
          .append(escape(r.getActorServiceId()))
          .append(',')
          .append(escape(null)) // actorName — code cũ luôn null
          .append(',')
          .append(escape(r.getAction()))
          .append(',')
          .append(escape(r.getResourceType()))
          .append(',')
          .append(escape(r.getResourceId()))
          .append(',')
          .append(escape(r.getResourceName()))
          .append(',')
          .append(escape(r.getIpAddress()))
          .append(',')
          .append(escape(r.getRequestId()))
          .append(',')
          .append(escape(r.getReason()))
          .append('\n');
    }

    return new AuditLogExportResponse(
        csv.toString().getBytes(StandardCharsets.UTF_8),
        "audit-logs.csv",
        "text/csv;charset=UTF-8");
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private Specification<AuditLogEntity> spec(UUID environmentId, ListAuditLogsRequest request) {

    return (root, cq, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      if (environmentId != null) {
        predicates.add(cb.equal(root.get("environmentId"), environmentId));
      }
      if (request.actorUserId() != null) {
        predicates.add(cb.equal(root.get("actorUserId"), request.actorUserId()));
      }
      if (request.action() != null && !request.action().isBlank()) {
        predicates.add(cb.equal(root.get("action"), request.action()));
      }
      if (request.resourceType() != null && !request.resourceType().isBlank()) {
        predicates.add(cb.equal(root.get("resourceType"), request.resourceType()));
      }
      if (request.resourceId() != null && !request.resourceId().isBlank()) {
        predicates.add(cb.equal(root.get("resourceId"), request.resourceId()));
      }
      if (request.createdAfter() != null) {
        predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), request.createdAfter()));
      }
      if (request.createdBefore() != null) {
        predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), request.createdBefore()));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }

  private String escape(Object value) {
    if (value == null) {
      return "";
    }
    String s = String.valueOf(value).replace("\"", "\"\"");
    return "\"" + s + "\"";
  }
}
