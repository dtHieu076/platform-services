package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

public record WalAppendResult(
    long firstSequence, long lastSequence, int recordCount, long bytesWritten) {

  public WalAppendResult {
    if (recordCount < 0) {
      throw new IllegalArgumentException("recordCount must be non-negative");
    }
    if (recordCount > 0) {
      if (firstSequence <= 0 || lastSequence < firstSequence) {
        throw new IllegalArgumentException(
            "invalid sequence range: [" + firstSequence + ", " + lastSequence + "]");
      }
    }
    if (bytesWritten < 0) {
      throw new IllegalArgumentException("bytesWritten must be non-negative");
    }
  }

  public static WalAppendResult empty() {
    return new WalAppendResult(0L, 0L, 0, 0L);
  }

  public boolean isEmpty() {
    return recordCount == 0;
  }
}
