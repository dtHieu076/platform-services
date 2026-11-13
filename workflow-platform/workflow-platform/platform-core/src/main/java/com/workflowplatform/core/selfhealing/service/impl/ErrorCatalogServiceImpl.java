package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.ApproveCatalogSuggestionRequest;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.CatalogSuggestionResponse;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.CreateErrorCatalogEntryRequest;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.ErrorCatalogEntryResponse;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.ListCatalogRequest;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.UpdateErrorCatalogEntryRequest;
import com.workflowplatform.core.selfhealing.api.dto.mapper.ErrorCatalogEntryMapper;
import com.workflowplatform.core.selfhealing.domain.catalog.entity.ErrorCatalogEntryEntity;
import com.workflowplatform.core.selfhealing.domain.catalog.enums.CatalogSuggestionStatus;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.repository.ErrorCatalogEntryRepository;
import com.workflowplatform.core.selfhealing.repository.specification.ErrorCatalogEntrySpecification;
import com.workflowplatform.core.selfhealing.service.ErrorCatalogService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ErrorCatalogServiceImpl implements ErrorCatalogService {

  private final ErrorCatalogEntryRepository repo;
  private final ClockPort clock;

  @Override
  public ErrorCatalogEntryResponse create(
      UUID environmentId, CreateErrorCatalogEntryRequest req, UUID actorId) {
    Objects.requireNonNull(req, "request");
    if (req.code() == null || req.code().isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_CATALOG_CODE_REQUIRED");
    }
    FailureSeverity severity = parseSeverity(req.severity());
    Instant now = clock.now();
    ErrorCatalogEntryEntity e =
        ErrorCatalogEntryEntity.create(
            environmentId,
            req.code(),
            req.scopeProcessDefinitionId(),
            req.scopeJobType(),
            req.matchConditions(),
            req.businessMeaning(),
            req.ownerId(),
            severity,
            req.slaHours(),
            req.handlingPlan(),
            req.autoPolicy(),
            ErrorCatalogEntryEntity.SOURCE_MANUAL,
            now);
    return ErrorCatalogEntryMapper.toResponse(repo.save(e));
  }

  @Override
  public ErrorCatalogEntryResponse update(
      UUID environmentId, UUID entryId, UpdateErrorCatalogEntryRequest req, UUID actorId) {
    ErrorCatalogEntryEntity e = loadOrThrow(environmentId, entryId);
    Instant now = clock.now();

    if (req.code() != null && !req.code().isBlank()) e.setCode(req.code().trim());
    if (req.scopeProcessDefinitionId() != null)
      e.setScopeProcessDefinitionId(req.scopeProcessDefinitionId());
    if (req.scopeJobType() != null)
      e.setScopeJobType(req.scopeJobType().isBlank() ? null : req.scopeJobType());
    if (req.matchConditions() != null) e.setMatchConditions(req.matchConditions());
    if (req.businessMeaning() != null) e.setBusinessMeaning(req.businessMeaning());
    if (req.ownerId() != null) e.setOwnerId(req.ownerId());
    if (req.severity() != null) e.setSeverity(parseSeverity(req.severity()));
    if (req.slaHours() != null) e.setSlaHours(req.slaHours());
    if (req.handlingPlan() != null) e.setHandlingPlan(req.handlingPlan());
    if (req.autoPolicy() != null) e.setAutoPolicy(req.autoPolicy());
    if (req.enabled() != null) e.setEnabled(req.enabled());

    e.setUpdatedAt(now);
    return ErrorCatalogEntryMapper.toResponse(repo.save(e));
  }

  @Override
  public void delete(UUID environmentId, UUID entryId, UUID actorId) {
    ErrorCatalogEntryEntity e = loadOrThrow(environmentId, entryId);
    repo.delete(e);
  }

  @Override
  @Transactional(readOnly = true)
  public ErrorCatalogEntryResponse detail(UUID environmentId, UUID entryId) {
    return ErrorCatalogEntryMapper.toResponse(loadOrThrow(environmentId, entryId));
  }

  @Override
  @Transactional(readOnly = true)
  public PagedCatalog list(UUID environmentId, ListCatalogRequest req) {
    var pageable =
        PageRequest.of(
            req.safePage() - 1, req.safePageSize(), Sort.by(Sort.Direction.DESC, "updatedAt"));
    var spec = ErrorCatalogEntrySpecification.fromRequest(environmentId, req);
    Page<ErrorCatalogEntryEntity> page = repo.findAll(spec, pageable);
    return new PagedCatalog(
        page.getContent().stream().map(ErrorCatalogEntryMapper::toResponse).toList(),
        page.getTotalElements(),
        req.safePage(),
        req.safePageSize());
  }

  @Override
  @Transactional(readOnly = true)
  public List<CatalogSuggestionResponse> listSuggestions(UUID environmentId) {
    return repo
        .findBySourceAndSuggestionStatusOrderByCreatedAtDesc(
            ErrorCatalogEntryEntity.SOURCE_AI, CatalogSuggestionStatus.PENDING)
        .stream()
        .filter(e -> Objects.equals(e.getEnvironmentId(), environmentId))
        .map(ErrorCatalogEntryMapper::toSuggestion)
        .toList();
  }

  @Override
  public ErrorCatalogEntryResponse approveSuggestion(
      UUID environmentId, UUID entryId, ApproveCatalogSuggestionRequest req, UUID actorId) {
    ErrorCatalogEntryEntity e = loadOrThrow(environmentId, entryId);
    e.approve(actorId, clock.now());
    return ErrorCatalogEntryMapper.toResponse(repo.save(e));
  }

  @Override
  public ErrorCatalogEntryResponse rejectSuggestion(
      UUID environmentId, UUID entryId, ApproveCatalogSuggestionRequest req, UUID actorId) {
    ErrorCatalogEntryEntity e = loadOrThrow(environmentId, entryId);
    e.reject(actorId, clock.now());
    e.setEnabled(false);
    return ErrorCatalogEntryMapper.toResponse(repo.save(e));
  }

  private ErrorCatalogEntryEntity loadOrThrow(UUID environmentId, UUID entryId) {
    return repo.findById(entryId)
        .filter(e -> Objects.equals(e.getEnvironmentId(), environmentId))
        .orElseThrow(() ->
            BusinessException.of(
                ErrorCode.VALIDATION_ERROR, "Catalog entry not found: " + entryId));
  }

  private static FailureSeverity parseSeverity(String raw) {
    if (raw == null || raw.isBlank()) return FailureSeverity.MEDIUM;
    try {
      return FailureSeverity.valueOf(raw.trim().toUpperCase(java.util.Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "SELF_HEALING_INVALID_SEVERITY: " + raw);
    }
  }
}
