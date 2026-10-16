package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

/** Ném khi phát hiện WAL entry bị hỏng (magic sai, version sai, CRC mismatch). */
public class WalCorruptionException extends RuntimeException {

  public WalCorruptionException(String message) {
    super(message);
  }

  public WalCorruptionException(String message, Throwable cause) {
    super(message, cause);
  }
}
