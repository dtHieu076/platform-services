package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.dispatcher;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportDedupPolicy;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryZeebeExportDedupAdapter implements ZeebeExportDedupPort {
    private final ZeebeExportDedupPolicy policy;
    private final Set<String> processed = ConcurrentHashMap.newKeySet();

    public InMemoryZeebeExportDedupAdapter(ZeebeExportDedupPolicy policy) {
        this.policy = policy;
    }

    @Override
    public boolean alreadyProcessed(ZeebeExportedRecord record) {
        return processed.contains(policy.dedupKey(record));
    }

    @Override
    public void markProcessed(ZeebeExportedRecord record) {
        processed.add(policy.dedupKey(record));
    }
}
