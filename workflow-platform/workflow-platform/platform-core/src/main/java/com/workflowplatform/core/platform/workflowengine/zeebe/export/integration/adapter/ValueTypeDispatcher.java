package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response.ZeebeDispatchResultResponse;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DispatcherPort;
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
}
