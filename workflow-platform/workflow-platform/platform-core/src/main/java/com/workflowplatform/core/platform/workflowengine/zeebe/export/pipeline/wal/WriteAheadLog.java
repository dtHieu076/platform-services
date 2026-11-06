package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.time.Instant;
import java.util.List;

public interface WriteAheadLog extends AutoCloseable {

    WalAppendResult append(List<WalEntry> entries);

    void awaitDurable(long sequence);

    WalEntry read(long sequence);

    List<WalEntry> readRange(long fromSequence, int maxCount);

    long lastAppendedSequence();

    long lastDurableSequence();

    Instant lastActivityAt();

    @Override
    void close();
}
