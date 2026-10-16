package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeExportRecordHandler;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class HandlerRegistry {

  private final List<ZeebeExportRecordHandler> handlers;
  private final Map<String, ZeebeExportRecordHandler> byValueType;

  public HandlerRegistry(List<ZeebeExportRecordHandler> handlers) {
    this.handlers = handlers == null ? List.of() : List.copyOf(handlers);
    Map<String, ZeebeExportRecordHandler> m = new HashMap<>();
    for (ZeebeExportRecordHandler h : this.handlers) {
      // normalize key
      m.put(h.valueType().trim().toUpperCase(Locale.ROOT), h);
    }
    this.byValueType = Map.copyOf(m);
  }

  public Optional<ZeebeExportRecordHandler> find(ZeebeExportedRecord record) {
    if (record == null || record.valueType() == null) return Optional.empty();
    String normalized = record.valueType().trim().toUpperCase(Locale.ROOT);
    ZeebeExportRecordHandler direct = byValueType.get(normalized);
    if (direct != null) return Optional.of(direct);
    return handlers.stream().filter(h -> h.supports(record)).findFirst();
  }

  public Optional<ZeebeExportRecordHandler> find(String valueType) {
    if (valueType == null) return Optional.empty();
    return Optional.ofNullable(byValueType.get(valueType.trim().toUpperCase(Locale.ROOT)));
  }

  public Map<String, ZeebeExportRecordHandler> handlersByValueType() {
    return byValueType;
  }

  public List<ZeebeExportRecordHandler> all() {
    return handlers;
  }
}
