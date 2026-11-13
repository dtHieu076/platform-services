package com.workflowplatform.core.selfhealing.core.action;

import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationActionType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Nguồn sự thật duy nhất về các action có thể thực thi.
 *
 * <p>Được xây dựng từ tất cả {@link ActionDefinition} bean trong Spring context. Khi thêm action
 * mới: chỉ cần thêm 1 {@code @Bean ActionDefinition} — không sửa registry, không sửa tool layer.
 */
@Slf4j
@Component
public class ActionRegistry {

  private final Map<RemediationActionType, ActionDefinition> byType;
  private final Map<String, ActionDefinition> byId;

  public ActionRegistry(List<ActionDefinition> defs) {
    if (defs == null || defs.isEmpty()) {
      this.byType = Map.of();
      this.byId = Map.of();
      log.warn("action_registry_empty — no ActionDefinition bean found");
      return;
    }

    Map<RemediationActionType, ActionDefinition> typeMap = new LinkedHashMap<>();
    Map<String, ActionDefinition> idMap = new LinkedHashMap<>();

    for (ActionDefinition def : defs) {
      ActionDefinition prior = typeMap.putIfAbsent(def.actionType(), def);
      if (prior != null) {
        log.warn(
            "duplicate_action_type type={} keep={} drop={}",
            def.actionType(),
            prior.id(),
            def.id());
      }
      ActionDefinition priorId = idMap.putIfAbsent(def.id(), def);
      if (priorId != null) {
        log.warn(
            "duplicate_action_id id={} keep={} drop={}",
            def.id(),
            priorId.actionType(),
            def.actionType());
      }
    }

    this.byType = Map.copyOf(typeMap);
    this.byId = Map.copyOf(idMap);
    log.info(
        "action_registry_loaded actions={} types={} ids={}",
        byId.size(),
        byType.size(),
        byId.keySet());
  }

  public Optional<ActionDefinition> get(RemediationActionType type) {
    return type == null ? Optional.empty() : Optional.ofNullable(byType.get(type));
  }

  public Optional<ActionDefinition> getById(String id) {
    return id == null || id.isBlank() ? Optional.empty() : Optional.ofNullable(byId.get(id));
  }

  /** Snapshot toàn bộ action — dùng cho discovery / describe / prompt building. */
  public List<ActionDefinition> all() {
    return List.copyOf(byId.values());
  }

  public List<ActionDefinition> byRisk(RiskTier risk) {
    if (risk == null) return List.of();
    return byId.values().stream().filter(a -> a.risk() == risk).toList();
  }

  public Set<String> allIds() {
    return Set.copyOf(byId.keySet());
  }

  public boolean contains(String id) {
    return id != null && byId.containsKey(id);
  }

  /** Tiện cho log/prompt: "retry_incident | update_variable | terminate_instance | ..." */
  public String idList() {
    return byId.keySet().stream().collect(Collectors.joining(" | "));
  }
}
