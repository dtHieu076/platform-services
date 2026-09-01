package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.queue;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public final class InMemoryZeebeExportQueueAdapter implements ZeebeExportQueuePort {
    private final BlockingQueue<ZeebeExportedRecord> queue = new LinkedBlockingQueue<>();

    @Override
    public void put(ZeebeExportedRecord record) throws InterruptedException {
        queue.put(record);
    }

    @Override
    public ZeebeExportedRecord take() throws InterruptedException {
        return queue.take();
    }

    @Override
    public int size() {
        return queue.size();
    }
}
