package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class ReducerRegistry {

  private final Map<String, Reducer> byValueType;

  public ReducerRegistry(List<Reducer> reducers) {
    Map<String, Reducer> m = new HashMap<>();
    for (Reducer r : reducers) {
      m.put(r.valueType().trim().toUpperCase(Locale.ROOT), r);
    }
    this.byValueType = Map.copyOf(m);
  }

  public Optional<Reducer> find(ZeebeExportedRecord record) {
    if (record == null || record.valueType() == null) return Optional.empty();
    return Optional.ofNullable(byValueType.get(record.valueType().trim().toUpperCase(Locale.ROOT)));
  }

  public Optional<Reducer> find(String valueType) {
    if (valueType == null) return Optional.empty();
    return Optional.ofNullable(byValueType.get(valueType.trim().toUpperCase(Locale.ROOT)));
  }
}
