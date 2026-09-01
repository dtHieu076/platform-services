package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.usecase;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.ProcessZeebeExportedRecordCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.ProcessZeebeExportedRecordUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDispatcherPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeDispatchResult;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportRecordTypePolicy;

public final class ProcessZeebeExportedRecordHandler implements ProcessZeebeExportedRecordUseCase {
    private final ZeebeExportRecordTypePolicy recordTypePolicy;
    private final ZeebeExportDedupPort dedupPort;
    private final ZeebeExportDispatcherPort dispatcher;
    private final ZeebeExportDeadLetterPort deadLetter;

    public ProcessZeebeExportedRecordHandler(ZeebeExportRecordTypePolicy recordTypePolicy, ZeebeExportDedupPort dedupPort,
        ZeebeExportDispatcherPort dispatcher, ZeebeExportDeadLetterPort deadLetter) {
        this.recordTypePolicy = recordTypePolicy;
        this.dedupPort = dedupPort;
        this.dispatcher = dispatcher;
        this.deadLetter = deadLetter;
    }

    @Override
    public ZeebeDispatchResult execute(ProcessZeebeExportedRecordCommand command) {
        var record = command.record();
        if (!recordTypePolicy.processable(record)) {
            return ZeebeDispatchResult.skipped("command record skipped");
        }
        if (dedupPort.alreadyProcessed(record)) {
            return ZeebeDispatchResult.skipped("record already processed");
        }
        try {
            var result = dispatcher.dispatch(record);
            dedupPort.markProcessed(record);
            return result;
        } catch (RuntimeException ex) {
            deadLetter.record(record, ex.getMessage(), ex);
            throw ex;
        }
    }
}
