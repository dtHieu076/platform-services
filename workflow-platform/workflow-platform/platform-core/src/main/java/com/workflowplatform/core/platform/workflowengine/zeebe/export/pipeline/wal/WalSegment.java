package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Một segment file của WAL, được mmap để đọc/ghi.
 *
 * <p>Segment là append-only. Khi đầy (size vượt {@code maxSizeBytes}), segment bị đánh dấu "sealed"
 * và không nhận append nữa; WAL manager sẽ mở segment mới.
 *
 * <p><b>Thread-safety:</b> {@link #append(byte[])} chỉ được gọi từ một thread duy nhất tại một thời
 * điểm (được đảm bảo bởi {@code MmapWriteAheadLog}). {@link #read(long, int)} là read-only và an
 * toàn đa luồng.
 */
public final class WalSegment implements AutoCloseable {

  private final long segmentId;
  private final Path path;
  private final long maxSizeBytes;

  private final FileChannel fileChannel;
  private final MappedByteBuffer mappedBuffer;
  private final AtomicInteger writePosition;
  private final AtomicBoolean sealed;
  private final AtomicBoolean closed;

  private WalSegment(
      long segmentId,
      Path path,
      long maxSizeBytes,
      FileChannel fileChannel,
      MappedByteBuffer mappedBuffer,
      int initialWritePosition) {
    this.segmentId = segmentId;
    this.path = path;
    this.maxSizeBytes = maxSizeBytes;
    this.fileChannel = fileChannel;
    this.mappedBuffer = mappedBuffer;
    this.writePosition = new AtomicInteger(initialWritePosition);
    this.sealed = new AtomicBoolean(false);
    this.closed = new AtomicBoolean(false);
  }

  // ============================================================
  // FACTORY
  // ============================================================

  /** Mở hoặc tạo segment. Nếu file đã tồn tại, tail được append tiếp. */
  public static WalSegment open(long segmentId, Path path, long maxSizeBytes) {
    Objects.requireNonNull(path, "path");
    try {
      boolean exists = Files.exists(path);
      if (!exists) {
        Files.createDirectories(path.getParent());
        Files.createFile(path);
      }

      FileChannel channel =
          FileChannel.open(
              path, StandardOpenOption.READ, StandardOpenOption.WRITE, StandardOpenOption.CREATE);

      long currentSize = channel.size();
      int mapSize = (int) Math.min(maxSizeBytes, Integer.MAX_VALUE);

      // Map toàn bộ vùng max size; positions vượt currentSize sẽ chưa được
      // commit xuống disk cho đến khi chúng ta append và force.
      MappedByteBuffer buffer = channel.map(FileChannel.MapMode.READ_WRITE, 0, mapSize);

      int writePos = (int) Math.min(currentSize, (long) mapSize);

      return new WalSegment(segmentId, path, maxSizeBytes, channel, buffer, writePos);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to open WAL segment " + path, e);
    }
  }

  // ============================================================
  // APPEND
  // ============================================================

  /**
   * Append bytes vào cuối segment. Không tự động force xuống disk; caller phải gọi {@link #force()}
   * để đảm bảo durability.
   *
   * @return offset mà bytes được ghi vào.
   * @throws SegmentFullException nếu không đủ chỗ.
   */
  public int append(byte[] bytes) {
    Objects.requireNonNull(bytes, "bytes");
    if (sealed.get()) {
      throw new IllegalStateException("Segment " + segmentId + " is sealed");
    }
    if (closed.get()) {
      throw new IllegalStateException("Segment " + segmentId + " is closed");
    }

    int length = bytes.length;
    int offset = writePosition.get();

    if (offset + length > maxSizeBytes) {
      throw new SegmentFullException(segmentId, offset, length, maxSizeBytes);
    }

    // mmap write — không đồng bộ, sẽ được flush bởi force() hoặc OS
    ByteBuffer duplicate = mappedBuffer.duplicate();
    duplicate.position(offset);
    duplicate.put(bytes);

    writePosition.addAndGet(length);
    return offset;
  }

  // ============================================================
  // READ
  // ============================================================

  public WalEntryCodec.Header peekHeader(int offset) {
    if (offset < 0 || offset >= writePosition.get()) {
      throw new IllegalArgumentException("offset out of range: " + offset);
    }
    return WalEntryCodec.decodeHeader(mappedBuffer, offset);
  }

  public WalEntry read(int offset) {
    if (offset < 0 || offset >= writePosition.get()) {
      throw new IllegalArgumentException("offset out of range: " + offset);
    }
    return WalEntryCodec.decode(mappedBuffer, offset);
  }

  // ============================================================
  // FLUSH
  // ============================================================

  /**
   * Force toàn bộ dữ liệu đã ghi xuống stable storage (msync). Đây là điểm chậm nhất trong
   * pipeline; cần batch nhiều append rồi mới force.
   */
  public void force() {
    if (closed.get()) {
      return;
    }
    mappedBuffer.force();
  }

  // ============================================================
  // SEALING
  // ============================================================

  /**
   * Đánh dấu segment này không nhận append nữa. Sau khi seal, chỉ còn read. Không close file
   * channel ngay để recovery vẫn đọc được.
   */
  public void seal() {
    sealed.set(true);
  }

  public boolean isSealed() {
    return sealed.get();
  }

  // ============================================================
  // STATE
  // ============================================================

  public long segmentId() {
    return segmentId;
  }

  public Path path() {
    return path;
  }

  public int writePosition() {
    return writePosition.get();
  }

  public long maxSizeBytes() {
    return maxSizeBytes;
  }

  public boolean isFull(int incomingBytes) {
    return writePosition.get() + incomingBytes > maxSizeBytes;
  }

  public long ageMillis() {
    try {
      return Files.getLastModifiedTime(path).toMillis();
    } catch (IOException e) {
      return 0L;
    }
  }

  // ============================================================
  // CLOSE
  // ============================================================

  @Override
  public void close() {
    if (!closed.compareAndSet(false, true)) {
      return;
    }
    try {
      mappedBuffer.force();
    } catch (RuntimeException ignored) {
      // best-effort
    }
    try {
      fileChannel.close();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to close segment " + path, e);
    }
  }

  /** Xóa file segment khỏi disk. Chỉ gọi khi đã chắc chắn không cần nữa. */
  public void deleteFile() {
    close();
    try {
      Files.deleteIfExists(path);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to delete segment " + path, e);
    }
  }

  /** Ném khi segment không đủ chỗ cho lần append tiếp theo. */
  public static final class SegmentFullException extends RuntimeException {
    public SegmentFullException(long segmentId, int offset, int incoming, long max) {
      super(
          "Segment "
              + segmentId
              + " full: offset="
              + offset
              + " incoming="
              + incoming
              + " max="
              + max);
    }
  }
}
