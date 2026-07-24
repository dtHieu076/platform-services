package com.workflowplatform.core.infrastructure.sync;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface IngestionQueue {
    void put(IngestTask task) throws InterruptedException;
    IngestTask take() throws InterruptedException;
    int size();

    record IngestTask(List<JsonNode> records, CompletableFuture<Void> persistenceFuture) {}
}
