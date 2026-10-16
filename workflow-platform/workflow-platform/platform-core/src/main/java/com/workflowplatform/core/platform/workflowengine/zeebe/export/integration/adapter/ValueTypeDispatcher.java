package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeDispatchResultResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DispatcherPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ValueTypeDispatcher implements DispatcherPort {

  private static final Logger log = LoggerFactory.getLogger(ValueTypeDispatcher.class);

  private final HandlerRegistry registry;

  public ValueTypeDispatcher(HandlerRegistry registry) {
    this.registry = registry;
  }

  @Override
  public ZeebeDispatchResultResponse dispatch(ZeebeExportedRecord record) {
    return registry
        .find(record)
        .map(
            handler -> {
              log.debug(
                  "Dispatch valueType={} intent={} -> handler={}",
                  record.valueType(),
                  record.intent(),
                  handler.getClass().getSimpleName());
              handler.handle(record);
              return ZeebeDispatchResultResponse.handled(handler.getClass().getSimpleName());
            })
        .orElseGet(
            () -> {
              log.warn(
                  "No handler registered for valueType={} intent={}",
                  record.valueType(),
                  record.intent());
              return ZeebeDispatchResultResponse.skipped(
                  "no handler for valueType=" + record.valueType());
            });
  }

  @Override
  public Map<String, ZeebeDispatchResultResponse> dispatchBatch(List<ZeebeExportedRecord> records) {
    Map<String, List<ZeebeExportedRecord>> byType = new LinkedHashMap<>();
    for (ZeebeExportedRecord r : records) {
      String vt = r.valueType() == null ? "UNKNOWN" : r.valueType();
      byType.computeIfAbsent(vt, k -> new ArrayList<>()).add(r);
    }

    Map<String, ZeebeDispatchResultResponse> result = new LinkedHashMap<>();
    for (var entry : byType.entrySet()) {
      String vt = entry.getKey();
      List<ZeebeExportedRecord> group = entry.getValue();

      var handlerOpt = registry.find(vt);
      if (handlerOpt.isEmpty()) {
        log.warn("no_handler_for_valueType valueType={} recordCount={}", vt, group.size());
        result.put(vt, ZeebeDispatchResultResponse.skipped("no handler for valueType=" + vt));
        continue;
      }
      try {
        handlerOpt.get().handleBatch(group);
        result.put(vt, ZeebeDispatchResultResponse.handled("batch:" + vt));
      } catch (RuntimeException e) {
        log.error(
            "handler_batch_failed valueType={} recordCount={} error={}",
            vt,
            group.size(),
            e.getMessage(),
            e);
        throw e;
      }
    }
    return result;
  }
}
