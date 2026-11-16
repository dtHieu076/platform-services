package com.workflowplatform.core.outboundwebhook.service.impl;

import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookDeliveryDto;
import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookEndpointDto;
import com.workflowplatform.core.outboundwebhook.dto.OutboundWebhookSubscriptionDto;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookDeliveryAttemptEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEndpointEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEventEntity;
import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookSubscriptionEntity;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookEventStatus;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookStatus;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookSubscriptionStatus;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookDeliveryAttemptRepository;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookEndpointRepository;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookEventRepository;
import com.workflowplatform.core.outboundwebhook.repository.OutboundWebhookSubscriptionRepository;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookQueryService;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import jakarta.persistence.criteria.Predicate;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class OutboundWebhookQueryServiceImpl implements OutboundWebhookQueryService {
  private static final int MAX_PAGE_SIZE = 200;
  private final OutboundWebhookEndpointRepository endpointRepository;
  private final OutboundWebhookSubscriptionRepository subscriptionRepository;
  private final OutboundWebhookEventRepository eventRepository;
  private final OutboundWebhookDeliveryAttemptRepository attemptRepository;
  private final ClockPort clock;

  @Override
  public OutboundWebhookEndpointDto.PageResponse listEndpoints(
      UUID environmentId, int page, int size, String search, String status, ActorPrincipal actor) {
    PageRequest pageRequest =
        PageRequest.of(
            normalizePage(page),
            normalizePageSize(size),
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    OutboundWebhookStatus parsedStatus = parseEndpointStatus(status);
    Specification<OutboundWebhookEndpointEntity> specification =
        (root, query, criteriaBuilder) -> {
          List<Predicate> predicates = new ArrayList<>();
          predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));
          predicates.add(criteriaBuilder.isNull(root.get("deletedAt")));
          if (search != null && !search.isBlank()) {
            String normalizedSearch = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            Predicate nameMatches =
                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), normalizedSearch);
            Predicate URLMatches =
                criteriaBuilder.like(
                    criteriaBuilder.lower(root.get("targetUrl")), normalizedSearch);
            predicates.add(criteriaBuilder.or(nameMatches, URLMatches));
          }
          if (parsedStatus != null) {
            predicates.add(criteriaBuilder.equal(root.get("status"), parsedStatus));
          }
          if (!actor.isPlatformAdmin()) {
            predicates.add(root.get("ownerTeamId").in(actor.teamScopeIds()));
          }
          return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    Page<OutboundWebhookEndpointEntity> result =
        endpointRepository.findAll(specification, pageRequest);
    return new OutboundWebhookEndpointDto.PageResponse(
        result.map(OutboundWebhookEndpointDto.Response::from).toList(),
        result.getTotalElements(),
        result.getNumber(),
        result.getSize());
  }

  @Override
  public OutboundWebhookEndpointDto.Response getEndpoint(
      UUID environmentId, UUID endpointId, ActorPrincipal actor) {
    OutboundWebhookEndpointEntity endpoint =
        endpointRepository
            .findByIdAndEnvironmentIdAndDeletedAtIsNull(endpointId, environmentId)
            .orElseThrow(() -> new IllegalArgumentException("OUTBOUND_WEBHOOK_ENDPOINT_NOT_FOUND"));
    requireCanRead(actor, endpoint.getOwnerTeamId());
    return OutboundWebhookEndpointDto.Response.from(endpoint);
  }

  @Override
  public OutboundWebhookSubscriptionDto.PageResponse listSubscriptions(
      UUID environmentId,
      int page,
      int size,
      UUID endpointId,
      String status,
      ActorPrincipal actor) {
    if (endpointId != null) {
      getEndpoint(environmentId, endpointId, actor);
    }
    PageRequest pageRequest =
        PageRequest.of(
            normalizePage(page),
            normalizePageSize(size),
            Sort.by(
                Sort.Order.desc("priority"), Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    OutboundWebhookSubscriptionStatus parsedStatus = parseSubscriptionStatus(status);
    Specification<OutboundWebhookSubscriptionEntity> specification =
        (root, query, criteriaBuilder) -> {
          List<Predicate> predicates = new ArrayList<>();
          predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));
          predicates.add(criteriaBuilder.isNull(root.get("deletedAt")));
          if (endpointId != null) {
            predicates.add(criteriaBuilder.equal(root.get("endpointId"), endpointId));
          }
          if (parsedStatus != null) {
            predicates.add(criteriaBuilder.equal(root.get("status"), parsedStatus));
          }
          if (!actor.isPlatformAdmin()) {
            predicates.add(root.get("ownerTeamId").in(actor.teamScopeIds()));
          }
          return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    Page<OutboundWebhookSubscriptionEntity> result =
        subscriptionRepository.findAll(specification, pageRequest);
    return new OutboundWebhookSubscriptionDto.PageResponse(
        result.map(OutboundWebhookSubscriptionDto.Response::from).toList(),
        result.getTotalElements(),
        result.getNumber(),
        result.getSize());
  }

  @Override
  public OutboundWebhookSubscriptionDto.Response getSubscription(
      UUID environmentId, UUID subscriptionId, ActorPrincipal actor) {
    OutboundWebhookSubscriptionEntity subscription =
        subscriptionRepository
            .findByIdAndEnvironmentIdAndDeletedAtIsNull(subscriptionId, environmentId)
            .orElseThrow(
                () -> new IllegalArgumentException("OUTBOUND_WEBHOOK_SUBSCRIPTION_NOT_FOUND"));
    requireCanRead(actor, subscription.getOwnerTeamId());
    return OutboundWebhookSubscriptionDto.Response.from(subscription);
  }

  @Override
  public OutboundWebhookDeliveryDto.PageResponse<OutboundWebhookDeliveryDto.AttemptResponse>
      listAttempts(
          UUID environmentId,
          UUID endpointId,
          int page,
          int size,
          Instant from,
          Instant to,
          ActorPrincipal actor) {
    validateTimeRange(from, to);
    getEndpoint(environmentId, endpointId, actor);
    PageRequest pageRequest =
        PageRequest.of(
            normalizePage(page),
            normalizePageSize(size),
            Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")));
    Specification<OutboundWebhookDeliveryAttemptEntity> specification =
        (root, query, criteriaBuilder) -> {
          List<Predicate> predicates = new ArrayList<>();
          predicates.add(criteriaBuilder.equal(root.get("endpointId"), endpointId));
          if (from != null) {
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("occurredAt"), from));
          }
          if (to != null) {
            predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("occurredAt"), to));
          }
          return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    Page<OutboundWebhookDeliveryAttemptEntity> result =
        attemptRepository.findAll(specification, pageRequest);
    return new OutboundWebhookDeliveryDto.PageResponse<>(
        result.map(OutboundWebhookDeliveryDto.AttemptResponse::from).toList(),
        result.getTotalElements(),
        result.getNumber(),
        result.getSize());
  }

  @Override
  public OutboundWebhookDeliveryDto.PageResponse<OutboundWebhookDeliveryDto.DeadLetterResponse>
      listDeadLetters(
          UUID environmentId, UUID endpointId, int page, int size, ActorPrincipal actor) {
    getEndpoint(environmentId, endpointId, actor);
    PageRequest pageRequest =
        PageRequest.of(
            normalizePage(page),
            normalizePageSize(size),
            Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));
    Specification<OutboundWebhookEventEntity> specification =
        (root, query, criteriaBuilder) ->
            criteriaBuilder.and(
                criteriaBuilder.equal(root.get("environmentId"), environmentId),
                criteriaBuilder.equal(root.get("endpointId"), endpointId),
                criteriaBuilder.equal(root.get("status"), OutboundWebhookEventStatus.DEAD_LETTER));
    Page<OutboundWebhookEventEntity> result = eventRepository.findAll(specification, pageRequest);
    return new OutboundWebhookDeliveryDto.PageResponse<>(
        result.map(OutboundWebhookDeliveryDto.DeadLetterResponse::from).toList(),
        result.getTotalElements(),
        result.getNumber(),
        result.getSize());
  }

  @Override
  public OutboundWebhookDeliveryDto.Metrics metrics(
      UUID environmentId, UUID endpointId, ActorPrincipal actor) {
    getEndpoint(environmentId, endpointId, actor);
    Instant since = clock.now().minus(Duration.ofHours(24));
    long delivered =
        eventRepository.countByEndpointIdAndStatusAndOccurredAtAfter(
            endpointId, OutboundWebhookEventStatus.DELIVERED, since);
    long attemptCount = attemptRepository.countByEndpointIdAndOccurredAtAfter(endpointId, since);
    long deadLetterCount =
        eventRepository.countByEndpointIdAndStatus(
            endpointId, OutboundWebhookEventStatus.DEAD_LETTER);
    double successRate = attemptCount == 0 ? 0.0 : (double) delivered / attemptCount;
    Double p95LatencyMs = attemptRepository.calculateP95Latency(endpointId, since);
    Instant oldestPendingAt = eventRepository.findOldestPendingAt(endpointId);
    return new OutboundWebhookDeliveryDto.Metrics(
        delivered, attemptCount, deadLetterCount, successRate, p95LatencyMs, oldestPendingAt);
  }

  @Override
  public OutboundWebhookDeliveryDto.Overview overview(UUID environmentId, ActorPrincipal actor) {
    Instant since = clock.now().minus(Duration.ofHours(24));
    long activeEndpoints =
        endpointRepository.count((root, query, cb) ->
            cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                cb.equal(root.get("status"), OutboundWebhookStatus.ACTIVE),
                cb.isNull(root.get("deletedAt"))));
    long pausedEndpoints =
        endpointRepository.count((root, query, cb) ->
            cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                cb.equal(root.get("status"), OutboundWebhookStatus.PAUSED),
                cb.isNull(root.get("deletedAt"))));
    long autoPausedEndpoints =
        endpointRepository.count((root, query, cb) ->
            cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                cb.equal(root.get("status"), OutboundWebhookStatus.AUTO_PAUSED),
                cb.isNull(root.get("deletedAt"))));
    long activeSubscriptions =
        subscriptionRepository.count((root, query, cb) ->
            cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                cb.equal(root.get("status"), OutboundWebhookSubscriptionStatus.ACTIVE),
                cb.isNull(root.get("deletedAt"))));
    long delivered =
        eventRepository.count((root, query, cb) ->
            cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                cb.equal(root.get("status"), OutboundWebhookEventStatus.DELIVERED),
                cb.greaterThanOrEqualTo(root.get("occurredAt"), since)));
    long attempts =
        attemptRepository.count(
            (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("occurredAt"), since));
    long deadLetters =
        eventRepository.count((root, query, cb) ->
            cb.and(
                cb.equal(root.get("environmentId"), environmentId),
                cb.equal(root.get("status"), OutboundWebhookEventStatus.DEAD_LETTER)));
    double successRate = attempts == 0 ? 0.0 : (double) delivered / attempts;
    return new OutboundWebhookDeliveryDto.Overview(
        activeEndpoints,
        pausedEndpoints,
        autoPausedEndpoints,
        activeSubscriptions,
        delivered,
        attempts,
        deadLetters,
        successRate,
        null,
        null);
  }

  @Override
  public List<OutboundWebhookSubscriptionDto.EventTypeResponse> listEventTypes() {
    List<String> textOps = List.of("EQ", "NEQ", "CONTAINS", "STARTSWITH", "EXISTS");
    List<String> numOps = List.of("EQ", "NEQ", "GT", "GTE", "LT", "LTE");

    return List.of(
        // 1. Vòng đời quy trình
        new OutboundWebhookSubscriptionDto.EventTypeResponse(
            "process.instance.completed",
            "Quy trình hoàn thành",
            "Phát ra khi một luồng quy trình (workflow instance) kết thúc thành công",
            "PROCESS",
            "1.0",
            List.of(
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "processDefinitionKey", "Mã quy trình", null, "STRING", textOps, List.of()),
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "businessKey", "Mã nghiệp vụ", null, "STRING", textOps, List.of()),
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "durationMs", "Thời gian chạy (ms)", null, "NUMBER", numOps, List.of())),
            Map.of(
                "processInstanceKey", "2251799813685250",
                "processDefinitionKey", "order-fulfillment",
                "businessKey", "ORD-2026-9981",
                "status", "COMPLETED",
                "durationMs", 4520,
                "completedAt", Instant.now().toString())),

        // 2. Nhiệm vụ người dùng
        new OutboundWebhookSubscriptionDto.EventTypeResponse(
            "user_task.assigned",
            "Giao việc cho người dùng",
            "Phát ra khi có một User Task được phân công xử lý cho cá nhân hoặc nhóm",
            "USER_TASK",
            "1.0",
            List.of(
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "taskName", "Tên nhiệm vụ", null, "STRING", textOps, List.of()),
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "assignee", "Người được giao", null, "STRING", textOps, List.of()),
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "candidateGroup", "Nhóm phụ trách", null, "STRING", textOps, List.of())),
            Map.of(
                "taskId", "task-8831",
                "taskName", "Phê duyệt hồ sơ tín dụng",
                "assignee", "nguyen.van.a",
                "candidateGroup", "RISK_APPROVER",
                "priority", 50,
                "dueDate", Instant.now().plus(Duration.ofDays(1)).toString())),

        // 3. Sự cố vận hành
        new OutboundWebhookSubscriptionDto.EventTypeResponse(
            "incident.created",
            "Sự cố quy trình phát sinh",
            "Phát sinh khi một tác vụ gặp lỗi kỹ thuật không thể tự phục hồi (VD: Gọi REST API lỗi"
                + " 500)",
            "INCIDENT",
            "1.0",
            List.of(
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "errorType", "Loại lỗi", null, "STRING", textOps, List.of()),
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "activityId", "Bước gặp sự cố", null, "STRING", textOps, List.of())),
            Map.of(
                "incidentKey", "4503599627370500",
                "errorType", "HTTP_504_GATEWAY_TIMEOUT",
                "errorMessage", "Connect to payment-service.internal timed out after 5000ms",
                "activityId", "Activity_CallPaymentGateway")),

        // 4. Sự kiện nghiệp vụ
        new OutboundWebhookSubscriptionDto.EventTypeResponse(
            "payment.succeeded",
            "Thanh toán thành công",
            "Giao dịch thanh toán được xác nhận hợp lệ qua cổng thanh toán",
            "BUSINESS",
            "1.0",
            List.of(
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "amount", "Số tiền thanh toán", null, "NUMBER", numOps, List.of()),
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "currency", "Loại tiền tệ", null, "STRING", textOps, List.of()),
                new OutboundWebhookSubscriptionDto.FilterableField(
                    "paymentMethod", "Phương thức thanh toán", null, "STRING", textOps, List.of())),
            Map.of(
                "transactionId", "TXN-902183",
                "orderId", "ORD-2026-9981",
                "amount", 15000000,
                "currency", "VND",
                "paymentMethod", "BANK_TRANSFER",
                "paidAt", Instant.now().toString())));
  }

  private OutboundWebhookStatus parseEndpointStatus(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    try {
      return OutboundWebhookStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_ENDPOINT_STATUS_INVALID", exception);
    }
  }

  private OutboundWebhookSubscriptionStatus parseSubscriptionStatus(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    try {
      return OutboundWebhookSubscriptionStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_SUBSCRIPTION_STATUS_INVALID", exception);
    }
  }

  private int normalizePage(int page) {
    return Math.max(0, page);
  }

  private int normalizePageSize(int size) {
    if (size < 1) {
      return 20;
    }
    return Math.min(size, MAX_PAGE_SIZE);
  }

  private void validateTimeRange(Instant from, Instant to) {
    if (from != null && to != null && to.isBefore(from)) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_TIME_RANGE_INVALID");
    }
  }

  private void requireCanRead(ActorPrincipal actor, UUID ownerTeamId) {
    if (actor.isPlatformAdmin()) {
      return;
    }
    if (!actor.teamScopeIds().contains(ownerTeamId)) {
      throw new SecurityException("OUTBOUND_WEBHOOK_ACCESS_DENIED");
    }
  }
}
