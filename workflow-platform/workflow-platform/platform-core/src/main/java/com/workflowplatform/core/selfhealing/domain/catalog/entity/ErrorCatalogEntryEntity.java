package com.workflowplatform.core.selfhealing.domain.catalog.entity;

import com.workflowplatform.core.selfhealing.domain.catalog.enums.CatalogSuggestionStatus;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureSeverity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "error_catalog_entries")
@Getter
@Setter
@NoArgsConstructor
public class ErrorCatalogEntryEntity {

  public static final String SOURCE_MANUAL = "MANUAL";
  public static final String SOURCE_AI = "AI_SUGGESTED";

  @Id private UUID id;

  @Column(name = "environment_id", nullable = false)
  private UUID environmentId;

  @Column(name = "code", nullable = false, length = 100)
  private String code;

  @Column(name = "scope_process_definition_id")
  private UUID scopeProcessDefinitionId;

  @Column(name = "scope_job_type", length = 255)
  private String scopeJobType;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "playbook_json", columnDefinition = "jsonb")
  private Map<String, Object> playbookJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "match_conditions", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> matchConditions;

  @Column(name = "business_meaning", columnDefinition = "TEXT")
  private String businessMeaning;

  @Column(name = "owner_id")
  private UUID ownerId;

  @Enumerated(EnumType.STRING)
  @Column(name = "severity", nullable = false, length = 16)
  private FailureSeverity severity;

  @Column(name = "sla_hours")
  private Integer slaHours;

  @Column(name = "handling_plan", columnDefinition = "TEXT")
  private String handlingPlan;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "auto_policy", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> autoPolicy;

  @Column(name = "source", nullable = false, length = 16)
  private String source;

  @Enumerated(EnumType.STRING)
  @Column(name = "suggestion_status", length = 16)
  private CatalogSuggestionStatus suggestionStatus;

  @Column(name = "approved_by")
  private UUID approvedBy;

  @Column(name = "approved_at")
  private Instant approvedAt;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public static ErrorCatalogEntryEntity create(
      UUID environmentId,
      String code,
      UUID scopeProcessDefinitionId,
      String scopeJobType,
      Map<String, Object> matchConditions,
      String businessMeaning,
      UUID ownerId,
      FailureSeverity severity,
      Integer slaHours,
      String handlingPlan,
      Map<String, Object> autoPolicy,
      String source,
      Instant now) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(code, "code");
    ErrorCatalogEntryEntity e = new ErrorCatalogEntryEntity();
    e.setId(UUID.randomUUID());
    e.setEnvironmentId(environmentId);
    e.setCode(code.trim());
    e.setScopeProcessDefinitionId(scopeProcessDefinitionId);
    e.setScopeJobType(scopeJobType == null ? null : scopeJobType.trim());
    e.setMatchConditions(matchConditions == null ? Map.of() : Map.copyOf(matchConditions));
    e.setBusinessMeaning(businessMeaning);
    e.setOwnerId(ownerId);
    e.setSeverity(severity == null ? FailureSeverity.MEDIUM : severity);
    e.setSlaHours(slaHours);
    e.setHandlingPlan(handlingPlan);
    e.setAutoPolicy(autoPolicy == null ? Map.of() : Map.copyOf(autoPolicy));
    e.setSource(source == null ? SOURCE_MANUAL : source);
    e.setSuggestionStatus(SOURCE_AI.equals(e.getSource()) ? CatalogSuggestionStatus.PENDING : null);
    e.setEnabled(true);
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public static ErrorCatalogEntryEntity createPlaybookSuggestion(
      UUID environmentId,
      String code,
      UUID scopeProcessDefinitionId,
      String scopeJobType,
      Map<String, Object> matchConditions,
      String businessMeaning,
      FailureSeverity severity,
      String handlingPlan,
      Map<String, Object> playbookJson,
      Instant now) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(code, "code");
    ErrorCatalogEntryEntity e = new ErrorCatalogEntryEntity();
    e.setId(UUID.randomUUID());
    e.setEnvironmentId(environmentId);
    e.setCode(code.trim());
    e.setScopeProcessDefinitionId(scopeProcessDefinitionId);
    e.setScopeJobType(scopeJobType == null ? null : scopeJobType.trim());
    e.setMatchConditions(matchConditions == null ? Map.of() : Map.copyOf(matchConditions));
    e.setBusinessMeaning(businessMeaning);
    e.setOwnerId(null);
    e.setSeverity(severity == null ? FailureSeverity.MEDIUM : severity);
    e.setSlaHours(null);
    e.setHandlingPlan(handlingPlan);
    e.setAutoPolicy(Map.of());
    e.setPlaybookJson(playbookJson == null ? Map.of() : Map.copyOf(playbookJson));
    e.setSource(SOURCE_AI);
    e.setSuggestionStatus(CatalogSuggestionStatus.PENDING);
    e.setEnabled(true);
    e.setCreatedAt(now);
    e.setUpdatedAt(now);
    return e;
  }

  public void approve(UUID approverId, Instant now) {
    this.suggestionStatus = CatalogSuggestionStatus.APPROVED;
    this.approvedBy = approverId;
    this.approvedAt = now;
    this.updatedAt = now;
  }

  public void reject(UUID approverId, Instant now) {
    this.suggestionStatus = CatalogSuggestionStatus.REJECTED;
    this.approvedBy = approverId;
    this.approvedAt = now;
    this.updatedAt = now;
  }
}
