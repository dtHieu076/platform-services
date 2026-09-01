package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.dispatcher;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import java.util.List;
import java.util.Optional;

public final class ZeebeExportRecordHandlerRegistry {
    private final List<ZeebeExportRecordHandler> handlers;

    public ZeebeExportRecordHandlerRegistry(List<ZeebeExportRecordHandler> handlers) {
        this.handlers = handlers == null ? List.of() : List.copyOf(handlers);
    }

    public Optional<ZeebeExportRecordHandler> find(ZeebeExportedRecord record) {
        return handlers.stream().filter(handler -> handler.supports(record)).findFirst();
    }
}
