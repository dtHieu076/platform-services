package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.worker;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.ProcessZeebeExportedRecordCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.ProcessZeebeExportedRecordUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

public final class ZeebeExportRecordWorker {
    private final ZeebeExportQueuePort queue;
    private final ProcessZeebeExportedRecordUseCase processor;
    private volatile boolean running;
    private Thread workerThread;

    public ZeebeExportRecordWorker(ZeebeExportQueuePort queue, ProcessZeebeExportedRecordUseCase processor) {
        this.queue = queue;
        this.processor = processor;
    }

    @PostConstruct
    public void start() {
        running = true;
        workerThread = new Thread(this::runLoop, "zeebe-export-record-worker");
        workerThread.setDaemon(true);
        workerThread.start();
    }

    @PreDestroy
    public void stop() {
        running = false;
        if (workerThread != null) {
            workerThread.interrupt();
        }
    }

    private void runLoop() {
        while (running) {
            try {
                processor.execute(new ProcessZeebeExportedRecordCommand(queue.take()));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
