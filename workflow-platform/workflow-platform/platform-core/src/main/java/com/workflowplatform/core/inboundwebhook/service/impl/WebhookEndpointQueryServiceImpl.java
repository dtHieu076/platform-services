package com.workflowplatform.core.inboundwebhook.service.impl;

import com.workflowplatform.core.inboundwebhook.dto.request.ListWebhookEndpointsRequest;
import com.workflowplatform.core.inboundwebhook.dto.request.ListWebhookEventsRequest;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointPageResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEndpointResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEventDetailResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookEventPageResponse;
import com.workflowplatform.core.inboundwebhook.dto.response.WebhookStatsResponse;
import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import com.workflowplatform.core.inboundwebhook.entity.enums.WebhookEventStatus;
import com.workflowplatform.core.inboundwebhook.mapper.WebhookEndpointMapper;
import com.workflowplatform.core.inboundwebhook.mapper.WebhookEventMapper;
import com.workflowplatform.core.inboundwebhook.repository.WebhookEndpointRepository;
import com.workflowplatform.core.inboundwebhook.repository.WebhookEventRepository;
import com.workflowplatform.core.inboundwebhook.service.WebhookEndpointQueryService;
import com.workflowplatform.core.inboundwebhook.service.WebhookPublicUrlResolver;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import jakarta.persistence.criteria.Predicate;
import java.time.Duration;
import java.time.Instant;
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
public class WebhookEndpointQueryServiceImpl implements WebhookEndpointQueryService {

  private final WebhookEndpointRepository endpoints;
  private final WebhookEventRepository events;
  private final ClockPort clock;

  private final WebhookPublicUrlResolver publicUrlResolver;

  // ============================================================
  // LIST ENDPOINTS
  // ============================================================

  @Override
  public WebhookEndpointPageResponse list(UUID environmentId, ListWebhookEndpointsRequest request) {
    String baseUrl = publicUrlResolver.resolve();

    var pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            sort(request.safeSortBy(), request.safeSortDir()));

    var page = endpoints.findAll(spec(environmentId, request), pageable);

    List<WebhookEndpointResponse> items =
        page.getContent().stream().map(e -> WebhookEndpointMapper.toResponse(e, baseUrl)).toList();

    return new WebhookEndpointPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // DETAIL ENDPOINT
  // ============================================================

  @Override
  public WebhookEndpointResponse detail(UUID environmentId, UUID endpointId) {
    String baseUrl = publicUrlResolver.resolve();
    return WebhookEndpointMapper.toResponse(loadOrThrow(environmentId, endpointId), baseUrl);
  }

  // ============================================================
  // LIST EVENTS
  // ============================================================

  @Override
  public WebhookEventPageResponse listEvents(
      UUID environmentId, UUID endpointId, ListWebhookEventsRequest request) {

    loadOrThrow(environmentId, endpointId);

    var pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            Sort.by(Sort.Direction.DESC, "receivedAt"));

    var page =
        events.findAll(
            (root, cq, cb) -> {
              List<Predicate> preds = new ArrayList<>();
              preds.add(cb.equal(root.get("endpointId"), endpointId));
              preds.add(cb.equal(root.get("environmentId"), environmentId));
              if (request.status() != null && !request.status().isBlank()) {
                preds.add(cb.equal(root.get("status"), request.status()));
              }
              if (request.receivedAfter() != null) {
                preds.add(cb.greaterThanOrEqualTo(root.get("receivedAt"), request.receivedAfter()));
              }
              if (request.receivedBefore() != null) {
                preds.add(cb.lessThanOrEqualTo(root.get("receivedAt"), request.receivedBefore()));
              }
              return cb.and(preds.toArray(new Predicate[0]));
            },
            pageable);

    var items = page.getContent().stream().map(WebhookEventMapper::toListItem).toList();

    return new WebhookEventPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // EVENT DETAIL
  // ============================================================

  @Override
  public WebhookEventDetailResponse eventDetail(UUID environmentId, UUID endpointId, UUID eventId) {

    return events
        .findByIdAndEndpointIdAndEnvironmentId(eventId, endpointId, environmentId)
        .map(WebhookEventMapper::toDetail)
        .orElseThrow(
            () ->
                BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "Webhook event not found: " + eventId));
  }

  // ============================================================
  // STATS (24h)
  // ============================================================

  @Override
  public WebhookStatsResponse stats(UUID environmentId, UUID endpointId) {
    loadOrThrow(environmentId, endpointId);

    Instant since = clock.now().minus(Duration.ofHours(24));
    long total = events.countSince(endpointId, since);
    long success =
        events.countByStatusSince(endpointId, WebhookEventStatus.PROCESSED.dbValue(), since);
    long duplicated =
        events.countByStatusSince(endpointId, WebhookEventStatus.DUPLICATED.dbValue(), since);

    long rejected =
        events.countByStatusInSince(
            endpointId,
            List.of(
                WebhookEventStatus.REJECTED_SIGNATURE.dbValue(),
                WebhookEventStatus.REJECTED_IP.dbValue(),
                WebhookEventStatus.REJECTED_RATE_LIMIT.dbValue()),
            since);

    long failed =
        events.countByStatusSince(
            endpointId, WebhookEventStatus.PROCESSING_FAILED.dbValue(), since);

    long processedLike = success + duplicated;
    double successRate = total == 0 ? 0.0 : (double) processedLike / total;

    return new WebhookStatsResponse(total, success, failed, rejected, successRate);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private WebhookEndpointEntity loadOrThrow(UUID environmentId, UUID endpointId) {
    return endpoints
        .findByIdAndEnvironmentIdAndDeletedAtIsNull(endpointId, environmentId)
        .orElseThrow(
            () ->
                BusinessException.of(
                    ErrorCode.WEBHOOK_ENDPOINT_NOT_FOUND,
                    "Webhook endpoint not found: " + endpointId));
  }

  private Specification<WebhookEndpointEntity> spec(
      UUID environmentId, ListWebhookEndpointsRequest req) {

    return (root, cq, cb) -> {
      List<Predicate> preds = new ArrayList<>();
      preds.add(cb.equal(root.get("environmentId"), environmentId));
      preds.add(cb.isNull(root.get("deletedAt")));

      if (req.search() != null && !req.search().isBlank()) {
        String pattern = "%" + req.search().trim().toLowerCase() + "%";
        preds.add(cb.like(cb.lower(root.get("name")), pattern));
      }
      if (req.provider() != null && !req.provider().isBlank()) {
        preds.add(cb.equal(cb.lower(root.get("provider")), req.provider().trim().toLowerCase()));
      }
      if (req.enabled() != null) {
        preds.add(cb.equal(root.get("enabled"), req.enabled()));
      }
      return cb.and(preds.toArray(new Predicate[0]));
    };
  }

  private Sort sort(String sortBy, String sortDir) {
    Sort.Direction dir = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    String property =
        switch (sortBy) {
          case "name", "provider", "enabled", "updatedAt" -> sortBy;
          default -> "createdAt";
        };
    return Sort.by(dir, property).and(Sort.by(Sort.Direction.ASC, "id"));
  }
}
