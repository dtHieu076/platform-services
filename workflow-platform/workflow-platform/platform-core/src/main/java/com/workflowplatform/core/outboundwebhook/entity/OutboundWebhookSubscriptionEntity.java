package com.workflowplatform.core.outboundwebhook.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.workflowplatform.core.outboundwebhook.client.OutboundWebhookHttpClient.DeliveryResult;
import com.workflowplatform.core.outboundwebhook.entity.enums.*;
import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbound_webhook_subscriptions")
@Getter
@NoArgsConstructor
public class OutboundWebhookSubscriptionEntity {
  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "endpoint_id", nullable = false)
  private UUID endpointId;

  @Column(nullable = false, length = 255)
  private String name;

  @Column(columnDefinition = "text")
  private String description;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "event_types", nullable = false, columnDefinition = "jsonb")
  private Set<String> eventTypes;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "filter_json", nullable = false, columnDefinition = "jsonb")
  private Filter filter;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "trigger_json", nullable = false, columnDefinition = "jsonb")
  private Trigger trigger;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "delivery_policy_json", nullable = false, columnDefinition = "jsonb")
  private DeliveryPolicy deliveryPolicy;

  @Column(name = "owner_team_id", nullable = false)
  private UUID ownerTeamId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private OutboundWebhookSubscriptionStatus status;

  @Column(nullable = false)
  private int priority;

  @Column(name = "start_at")
  private Instant startAt;

  @Column(name = "end_at")
  private Instant endAt;

  @Column(name = "created_by", nullable = false)
  private UUID createdBy;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "deleted_at")
  private Instant deletedAt;

  public static OutboundWebhookSubscriptionEntity create(
      UUID env,
      UUID endpoint,
      String name,
      String desc,
      Set<String> types,
      Filter filter,
      Trigger trigger,
      DeliveryPolicy policy,
      UUID team,
      int priority,
      Instant start,
      Instant end,
      UUID actor,
      Instant now) {
    var s = new OutboundWebhookSubscriptionEntity();
    s.id = UUID.randomUUID();
    s.environmentId = Objects.requireNonNull(env);
    s.endpointId = Objects.requireNonNull(endpoint);
    s.name = required(name, 255);
    s.description = optional(desc, 2000);
    s.eventTypes = validTypes(types);
    s.filter = filter == null ? Filter.none() : filter.validate();
    s.trigger = trigger == null ? Trigger.immediate() : trigger.validate();
    s.deliveryPolicy = policy == null ? DeliveryPolicy.defaults() : policy.validate();
    s.ownerTeamId = Objects.requireNonNull(team);
    s.priority = priority;
    s.startAt = start;
    s.endAt = end;
    s.createdBy = Objects.requireNonNull(actor);
    s.createdAt = now;
    s.updatedAt = now;
    s.status = OutboundWebhookSubscriptionStatus.ACTIVE;
    s.validateWindow();
    return s;
  }

  public void update(
      String name,
      String desc,
      Set<String> types,
      Filter filter,
      Trigger trigger,
      DeliveryPolicy policy,
      UUID team,
      int priority,
      Instant start,
      Instant end,
      Instant now) {
    requireUsable();
    this.name = required(name, 255);
    this.description = optional(desc, 2000);
    this.eventTypes = validTypes(types);
    this.filter = (filter == null ? Filter.none() : filter).validate();
    this.trigger = (trigger == null ? Trigger.immediate() : trigger).validate();
    this.deliveryPolicy = (policy == null ? DeliveryPolicy.defaults() : policy).validate();
    this.ownerTeamId = Objects.requireNonNull(team);
    this.priority = priority;
    this.startAt = start;
    this.endAt = end;
    validateWindow();
    updatedAt = now;
  }

  public void pause(Instant now) {
    requireUsable();
    status = OutboundWebhookSubscriptionStatus.PAUSED;
    updatedAt = now;
  }

  public void activate(Instant now) {
    requireUsable();
    status = OutboundWebhookSubscriptionStatus.ACTIVE;
    updatedAt = now;
  }

  public void delete(Instant now) {
    status = OutboundWebhookSubscriptionStatus.DELETED;
    deletedAt = now;
    updatedAt = now;
  }

  public boolean matches(String eventType, Map<String, Object> payload, Instant now) {
    return isActiveAt(now) && eventTypes.contains(eventType) && filter.matches(payload);
  }

  public boolean isActiveAt(Instant now) {
    return deletedAt == null
        && status.active()
        && (startAt == null || !now.isBefore(startAt))
        && (endAt == null || now.isBefore(endAt));
  }

  private void validateWindow() {
    if (startAt != null && endAt != null && !endAt.isAfter(startAt))
      throw new IllegalArgumentException("SUBSCRIPTION_TIME_WINDOW_INVALID");
  }

  private void requireUsable() {
    if (deletedAt != null) throw new IllegalStateException("SUBSCRIPTION_DELETED");
  }

  private static Set<String> validTypes(Set<String> v) {
    if (v == null || v.isEmpty()) throw new IllegalArgumentException("EVENT_TYPES_REQUIRED");
    return Set.copyOf(v);
  }

  private static String required(String v, int max) {
    String n = optional(v, max);
    if (n == null) throw new IllegalArgumentException("VALUE_REQUIRED");
    return n;
  }

  private static String optional(String v, int max) {
    if (v == null || v.isBlank()) return null;
    String n = v.trim();
    if (n.length() > max) throw new IllegalArgumentException("VALUE_TOO_LONG");
    return n;
  }

  public record Filter(FilterLogic logic, List<Condition> conditions, List<FilterGroup> groups) {
    public Filter {
      logic = logic == null ? FilterLogic.AND : logic;
      conditions = conditions == null ? List.of() : List.copyOf(conditions);
      groups = groups == null ? List.of() : List.copyOf(groups);
    }

    public static Filter none() {
      return new Filter(FilterLogic.AND, List.of(), List.of());
    }

    public Filter validate() {
      conditions.forEach(Condition::validate);
      groups.forEach(FilterGroup::validate);
      return this;
    }

    public boolean matches(Map<String, Object> payload) {
      if (conditions.isEmpty() && groups.isEmpty()) return true;
      boolean condMatches =
          conditions.isEmpty()
              || (logic == FilterLogic.AND
                  ? conditions.stream().allMatch(c -> c.matches(payload))
                  : conditions.stream().anyMatch(c -> c.matches(payload)));
      boolean grpMatches =
          groups.isEmpty()
              || (logic == FilterLogic.AND
                  ? groups.stream().allMatch(g -> g.matches(payload))
                  : groups.stream().anyMatch(g -> g.matches(payload)));
      if (logic == FilterLogic.AND) {
        return condMatches && grpMatches;
      } else {
        if (!conditions.isEmpty() && !groups.isEmpty()) {
          return conditions.stream().anyMatch(c -> c.matches(payload))
              || groups.stream().anyMatch(g -> g.matches(payload));
        }
        return conditions.isEmpty() ? grpMatches : condMatches;
      }
    }

    public enum FilterLogic {
      AND,
      OR
    }
  }

  public record FilterGroup(Filter.FilterLogic logic, List<Condition> conditions) {
    public FilterGroup {
      logic = logic == null ? Filter.FilterLogic.AND : logic;
      conditions = conditions == null ? List.of() : List.copyOf(conditions);
    }

    public void validate() {
      conditions.forEach(Condition::validate);
    }

    public boolean matches(Map<String, Object> payload) {
      if (conditions.isEmpty()) return true;
      return logic == Filter.FilterLogic.AND
          ? conditions.stream().allMatch(c -> c.matches(payload))
          : conditions.stream().anyMatch(c -> c.matches(payload));
    }
  }

  public record Condition(String field, FilterOperator operator, Object value) {
    public void validate() {
      if (field == null || field.isBlank() || operator == null)
        throw new IllegalArgumentException("FILTER_CONDITION_INVALID");
    }

    public boolean matches(Map<String, Object> payload) {
      Object actual = read(payload, field);
      return operator.test(actual, value);
    }

    private static Object read(Map<String, Object> m, String path) {
      if (m == null || path == null) return null;
      Object cur = m;
      for (String p : path.split("\\.")) {
        if (!(cur instanceof Map<?, ?> x)) return null;
        cur = x.get(p);
      }
      return cur;
    }

    public enum FilterOperator {
      EQ,
      NEQ,
      IN,
      NOTIN,
      GT,
      GTE,
      LT,
      LTE,
      EXISTS,
      NOTEXISTS,
      CONTAINS,
      STARTSWITH;

      boolean test(Object actual, Object expected) {
        return switch (this) {
          case EQ -> matchEqual(actual, expected);
          case NEQ -> !matchEqual(actual, expected);
          case EXISTS -> actual != null;
          case NOTEXISTS -> actual == null;
          case IN -> matchIn(actual, expected);
          case NOTIN -> !matchIn(actual, expected);
          case CONTAINS ->
              actual != null && expected != null && actual.toString().contains(expected.toString());
          case STARTSWITH ->
              actual != null
                  && expected != null
                  && actual.toString().startsWith(expected.toString());
          case GT -> cmp(actual, expected) > 0;
          case GTE -> cmp(actual, expected) >= 0;
          case LT -> cmp(actual, expected) < 0;
          case LTE -> cmp(actual, expected) <= 0;
        };
      }

      private static boolean matchEqual(Object a, Object e) {
        if (a == null && e == null) return true;
        if (a == null || e == null) return false;
        // Hỗ trợ ép kiểu Boolean (tránh lỗi "true" == true)
        if (a instanceof Boolean || e instanceof Boolean) {
          return Boolean.parseBoolean(a.toString()) == Boolean.parseBoolean(e.toString());
        }
        // Hỗ trợ số học
        try {
          return cmp(a, e) == 0;
        } catch (Exception ignored) {
          return Objects.equals(a.toString().trim(), e.toString().trim());
        }
      }

      // Khắc phục lỗi toán tử IN / NOTIN nhận chuỗi phân tách dấu phẩy
      private static boolean matchIn(Object actual, Object expected) {
        if (actual == null || expected == null) return false;
        if (expected instanceof Collection<?> col) {
          return col.stream().anyMatch(item -> matchEqual(actual, item));
        }
        // Nếu UI gửi chuỗi "A, B, C"
        String[] parts = expected.toString().split(",");
        for (String part : parts) {
          if (matchEqual(actual, part.trim())) return true;
        }
        return false;
      }

      private static int cmp(Object a, Object b) {
        if (a == null || b == null) return -1;
        try {
          return new BigDecimal(a.toString().trim()).compareTo(new BigDecimal(b.toString().trim()));
        } catch (Exception x) {
          return a.toString().compareTo(b.toString());
        }
      }
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Trigger(
      TriggerMode mode,
      Integer windowSeconds,
      Integer threshold,
      Integer cooldownSeconds,
      List<String> groupByFields) {
    public Trigger {
      mode = mode == null ? TriggerMode.IMMEDIATE : mode;
      groupByFields = groupByFields == null ? List.of() : List.copyOf(groupByFields);
    }

    public static Trigger immediate() {
      return new Trigger(TriggerMode.IMMEDIATE, null, null, null, List.of());
    }

    public static Trigger aggregate(
        int windowSeconds, int threshold, int cooldownSeconds, List<String> groupByFields) {
      return new Trigger(
              TriggerMode.AGGREGATE, windowSeconds, threshold, cooldownSeconds, groupByFields)
          .validate();
    }

    public Trigger validate() {
      if (mode == TriggerMode.IMMEDIATE) {
        return this;
      }
      if (windowSeconds == null || windowSeconds < 1) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_TRIGGER_WINDOW_INVALID");
      }
      if (threshold == null || threshold < 1) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_TRIGGER_THRESHOLD_INVALID");
      }
      if (cooldownSeconds != null && cooldownSeconds < 0) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_TRIGGER_COOLDOWN_INVALID");
      }
      return this;
    }

    @JsonIgnore
    public boolean isImmediate() {
      return mode == TriggerMode.IMMEDIATE;
    }

    @JsonIgnore
    public boolean requiresAggregation() {
      return mode == TriggerMode.AGGREGATE;
    }

    public int resolvedCooldownSeconds() {
      return cooldownSeconds == null ? 0 : cooldownSeconds;
    }

    public enum TriggerMode {
      IMMEDIATE,
      AGGREGATE
    }
  }

  public record DeliveryPolicy(
      int maxAttempts,
      long maxEventAgeSeconds,
      long initialDelaySeconds,
      long maxDelaySeconds,
      double backoffMultiplier,
      Set<Integer> retryableStatusCodes) {
    public DeliveryPolicy {
      retryableStatusCodes =
          retryableStatusCodes == null
              ? Set.of(408, 425, 429, 500, 502, 503, 504)
              : Set.copyOf(retryableStatusCodes);
    }

    public static DeliveryPolicy defaults() {
      return new DeliveryPolicy(
          6, 86_400, 30, 21_600, 2.0, Set.of(408, 425, 429, 500, 502, 503, 504));
    }

    public DeliveryPolicy validate() {
      if (maxAttempts < 1 || maxAttempts > 100) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_MAX_ATTEMPTS_INVALID");
      }
      if (maxEventAgeSeconds < 60) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_MAX_EVENT_AGE_INVALID");
      }
      if (initialDelaySeconds < 1) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_INITIAL_DELAY_INVALID");
      }
      if (maxDelaySeconds < initialDelaySeconds) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_MAX_DELAY_INVALID");
      }
      if (backoffMultiplier < 1.0) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_BACKOFF_MULTIPLIER_INVALID");
      }
      for (Integer status : retryableStatusCodes) {
        if (status == null || status < 100 || status > 599) {
          throw new IllegalArgumentException("OUTBOUND_WEBHOOK_RETRYABLE_STATUS_INVALID");
        }
      }
      return this;
    }

    public Instant calculateDeadline(Instant occurredAt) {
      Objects.requireNonNull(occurredAt, "occurredAt");
      return occurredAt.plusSeconds(maxEventAgeSeconds);
    }

    public RetryDecision decideRetry(
        int currentAttemptNumber, DeliveryResult result, Instant deadline, Instant now) {
      Objects.requireNonNull(result);
      Objects.requireNonNull(deadline);
      Objects.requireNonNull(now);
      if (result.success()) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_SUCCESS_RESULT_CANNOT_RETRY");
      }
      if (currentAttemptNumber >= maxAttempts) {
        return RetryDecision.deadLetter("OUTBOUND_WEBHOOK_MAX_ATTEMPTS_REACHED");
      }
      if (!now.isBefore(deadline)) {
        return RetryDecision.deadLetter("OUTBOUND_WEBHOOK_EVENT_EXPIRED");
      }
      if (!isRetryable(result)) {
        String suffix =
            result.httpStatus() == null
                ? result.failureClass() == null ? "UNKNOWN" : result.failureClass().name()
                : Integer.toString(result.httpStatus());
        return RetryDecision.deadLetter("OUTBOUND_WEBHOOK_FAILURE_NOT_RETRYABLE_" + suffix);
      }
      Instant nextAttemptAt = calculateNextAttemptAt(currentAttemptNumber, now);
      if (!nextAttemptAt.isBefore(deadline)) {
        return RetryDecision.deadLetter("OUTBOUND_WEBHOOK_NEXT_ATTEMPT_EXCEEDS_DEADLINE");
      }
      return RetryDecision.retryAt(nextAttemptAt);
    }

    public Instant calculateNextAttemptAt(int currentAttemptNumber, Instant now) {
      int exponent = Math.max(0, currentAttemptNumber - 1);
      double calculatedDelay = initialDelaySeconds * Math.pow(backoffMultiplier, exponent);
      long delaySeconds =
          Math.min(maxDelaySeconds, Math.max(initialDelaySeconds, Math.round(calculatedDelay)));
      return now.plusSeconds(delaySeconds);
    }

    public boolean isRetryable(DeliveryResult result) {
      if (result.httpStatus() != null) {
        return retryableStatusCodes.contains(result.httpStatus());
      }
      return result.failureClass() == OutboundWebhookFailureClass.TIMEOUT
          || result.failureClass() == OutboundWebhookFailureClass.NETWORK;
    }
  }

  public record RetryDecision(boolean retry, Instant nextAttemptAt, String reason) {
    public RetryDecision {
      if (retry && nextAttemptAt == null) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_RETRY_TIME_REQUIRED");
      }
      if (!retry && (reason == null || reason.isBlank())) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_DEAD_LETTER_REASON_REQUIRED");
      }
    }

    public static RetryDecision retryAt(Instant nextAttemptAt) {
      return new RetryDecision(true, nextAttemptAt, null);
    }

    public static RetryDecision deadLetter(String reason) {
      return new RetryDecision(false, null, reason);
    }
  }
}
