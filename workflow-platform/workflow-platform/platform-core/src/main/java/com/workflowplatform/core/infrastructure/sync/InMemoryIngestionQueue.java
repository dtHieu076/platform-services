package com.workflowplatform.core.infrastructure.sync;

import org.springframework.stereotype.Component;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Component
public class InMemoryIngestionQueue implements IngestionQueue {

    private static final int CAPACITY = 10_000;
    private final BlockingQueue<IngestTask> queue = new LinkedBlockingQueue<>(CAPACITY);

    @Override
    public void put(IngestTask task) throws InterruptedException {
        queue.put(task);
    }

    @Override
    public IngestTask take() throws InterruptedException {
        return queue.take();
    }

    @Override
    public int size() {
        return queue.size();
    }
}
