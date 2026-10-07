package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.dispatcher;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDispatcherPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeDispatchResult;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ZeebeValueTypeDispatcher implements ZeebeExportDispatcherPort {

  private static final Logger LOG = LoggerFactory.getLogger(ZeebeValueTypeDispatcher.class);

  private final ZeebeExportRecordHandlerRegistry registry;

  public ZeebeValueTypeDispatcher(ZeebeExportRecordHandlerRegistry registry) {
    this.registry = registry;
  }

  @Override
  public ZeebeDispatchResult dispatch(ZeebeExportedRecord record) {
    return registry
        .find(record)
        .map(
            handler -> {
              LOG.debug(
                  "Dispatch valueType={} intent={} -> handler={}",
                  record.valueType().value(),
                  record.intent() == null ? null : record.intent().value(),
                  handler.getClass().getSimpleName());
              handler.handle(record);
              return ZeebeDispatchResult.handled(handler.getClass().getSimpleName());
            })
        .orElseGet(
            () -> {
              LOG.warn(
                  "No handler registered for valueType={} intent={}",
                  record.valueType().value(),
                  record.intent() == null ? null : record.intent().value());
              return ZeebeDispatchResult.skipped(
                  "no handler for valueType=" + record.valueType().value());
            });
  }
}
