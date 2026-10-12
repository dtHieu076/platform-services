package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.ZeebeExportRecordHandler;
import java.util.List;
import java.util.Optional;

public final class HandlerRegistry {

  private final List<ZeebeExportRecordHandler> handlers;

  public HandlerRegistry(List<ZeebeExportRecordHandler> handlers) {
    this.handlers = handlers == null ? List.of() : List.copyOf(handlers);
  }

  public Optional<ZeebeExportRecordHandler> find(ZeebeExportedRecord record) {
    return handlers.stream().filter(h -> h.supports(record)).findFirst();
  }
}
