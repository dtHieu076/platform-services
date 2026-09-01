package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.dispatcher;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDispatcherPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeDispatchResult;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public final class ZeebeValueTypeDispatcher implements ZeebeExportDispatcherPort {
    private final ZeebeExportRecordHandlerRegistry registry;

    public ZeebeValueTypeDispatcher(ZeebeExportRecordHandlerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public ZeebeDispatchResult dispatch(ZeebeExportedRecord record) {
        return registry.find(record)
            .map(handler -> {
                handler.handle(record);
                return ZeebeDispatchResult.handled(handler.getClass().getSimpleName());
            })
            .orElseGet(() -> ZeebeDispatchResult.skipped("no handler for valueType=" + record.valueType().value()));
    }
}
