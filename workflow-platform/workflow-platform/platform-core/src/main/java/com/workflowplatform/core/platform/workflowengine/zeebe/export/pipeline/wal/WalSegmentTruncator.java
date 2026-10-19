package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** Cắt file segment về đúng kích thước hợp lệ sau khi recovery phát hiện corruption. */
public final class WalSegmentTruncator {

  private WalSegmentTruncator() {}

  public static void truncateTo(Path path, long size) {
    try (FileChannel ch = FileChannel.open(path, StandardOpenOption.WRITE)) {
      ch.truncate(size);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot truncate segment " + path + " to " + size, e);
    }
  }

  public static long sizeOf(Path path) {
    try {
      return Files.exists(path) ? Files.size(path) : -1L;
    } catch (IOException e) {
      return -1L;
    }
  }
}
