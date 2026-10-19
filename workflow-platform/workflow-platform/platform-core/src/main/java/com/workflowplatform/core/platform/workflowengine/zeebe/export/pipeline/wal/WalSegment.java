package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Segment file append-only, dùng FileChannel positional read/write (KHÔNG mmap).
 *
 * <p>Lý do bỏ mmap: mmap-toàn-bộ-file khiến file tự giãn lên max size trên Linux/macOS ngay khi
 * open, khiến size thực trả về sai sau restart → corruption. FileChannel positional write đảm bảo
 * file size phản ánh đúng dữ liệu đã ghi.
 */
public final class WalSegment implements AutoCloseable {

  private static final Logger LOG = LoggerFactory.getLogger(WalSegment.class);

  private final long segmentId;
  private final Path path;
  private final long maxSizeBytes;
  private final FileChannel channel;
  private final AtomicLong writePosition;
  private final AtomicLong durablePosition;
  private final AtomicBoolean sealed;
  private final AtomicBoolean closed;

  private WalSegment(
      long segmentId,
      Path path,
      long maxSizeBytes,
      FileChannel channel,
      long writePos,
      long durablePos) {
    this.segmentId = segmentId;
    this.path = path;
    this.maxSizeBytes = maxSizeBytes;
    this.channel = channel;
    this.writePosition = new AtomicLong(writePos);
    this.durablePosition = new AtomicLong(durablePos);
    this.sealed = new AtomicBoolean(false);
    this.closed = new AtomicBoolean(false);
  }

  public static WalSegment open(long segmentId, Path path, long maxSizeBytes) {
    Objects.requireNonNull(path, "path");
    try {
      if (!Files.exists(path)) {
        Files.createDirectories(path.getParent());
        Files.createFile(path);
      }
      FileChannel ch =
          FileChannel.open(
              path, StandardOpenOption.READ, StandardOpenOption.WRITE, StandardOpenOption.CREATE);
      long fileSize = ch.size();
      if (fileSize < WalSegmentHeader.SIZE) {
        // File mới hoặc rỗng → ghi header empty
        WalSegmentHeader header = WalSegmentHeader.empty(segmentId);
        writeAt(ch, ByteBuffer.wrap(header.encode()), 0);
        ch.force(true);
        return new WalSegment(
            segmentId, path, maxSizeBytes, ch, WalSegmentHeader.SIZE, WalSegmentHeader.SIZE);
      }
      ByteBuffer headerBuf = ByteBuffer.allocate(WalSegmentHeader.SIZE).order(ByteOrder.BIG_ENDIAN);
      readFullyAt(ch, headerBuf, 0);

      // Phát hiện legacy format (WAL cũ không có header) — rename và tạo file mới
      if (WalSegmentHeader.isLegacyHeader(headerBuf.array())) {
        ch.close();
        Path legacyPath =
            path.resolveSibling(path.getFileName() + ".legacy-" + System.currentTimeMillis());
        Files.move(path, legacyPath);
        LOG.warn(
            "wal_segment_legacy_detected segmentId={} path={} renamedTo={}",
            segmentId,
            path,
            legacyPath.getFileName());
        // Tạo lại file mới rỗng với header empty
        Files.createFile(path);
        FileChannel fresh =
            FileChannel.open(
                path, StandardOpenOption.READ, StandardOpenOption.WRITE, StandardOpenOption.CREATE);
        WalSegmentHeader emptyHeader = WalSegmentHeader.empty(segmentId);
        writeAt(fresh, ByteBuffer.wrap(emptyHeader.encode()), 0);
        fresh.force(true);
        return new WalSegment(
            segmentId, path, maxSizeBytes, fresh, WalSegmentHeader.SIZE, WalSegmentHeader.SIZE);
      }

      WalSegmentHeader header;
      try {
        header = WalSegmentHeader.decode(headerBuf.array());
      } catch (WalCorruptionException e) {
        LOG.warn(
            "wal_segment_header_corrupt segmentId={} error={} — rename and recreate",
            segmentId,
            e.getMessage());
        ch.close();
        Path corruptPath =
            path.resolveSibling(path.getFileName() + ".corrupt-" + System.currentTimeMillis());
        Files.move(path, corruptPath);
        Files.createFile(path);
        FileChannel fresh =
            FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE);
        writeAt(fresh, ByteBuffer.wrap(WalSegmentHeader.empty(segmentId).encode()), 0);
        fresh.force(true);
        return new WalSegment(
            segmentId, path, maxSizeBytes, fresh, WalSegmentHeader.SIZE, WalSegmentHeader.SIZE);
      }
      if (header.segmentId() != segmentId) {
        throw new WalCorruptionException(
            "segment id mismatch: expected " + segmentId + " got " + header.segmentId());
      }
      long effectiveWritePos = Math.max(WalSegmentHeader.SIZE, fileSize);
      long effectiveDurablePos = Math.min(header.lastDurablePosition(), fileSize);
      return new WalSegment(
          segmentId, path, maxSizeBytes, ch, effectiveWritePos, effectiveDurablePos);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to open WAL segment " + path, e);
    }
  }

  public int append(byte[] bytes) {
    Objects.requireNonNull(bytes, "bytes");
    if (sealed.get()) throw new IllegalStateException("segment " + segmentId + " sealed");
    if (closed.get()) throw new IllegalStateException("segment " + segmentId + " closed");
    long offset = writePosition.get();
    if (offset + bytes.length > maxSizeBytes) {
      throw new SegmentFullException(segmentId, offset, bytes.length, maxSizeBytes);
    }
    try {
      writeAt(channel, ByteBuffer.wrap(bytes), offset);
      writePosition.set(offset + bytes.length);
      return (int) offset;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public WalEntryCodec.Header peekHeader(long offset) {
    if (offset < 0 || offset >= writePosition.get()) {
      throw new IllegalArgumentException("offset out of range: " + offset);
    }
    ByteBuffer meta;
    try {
      meta = ByteBuffer.allocate(45).order(ByteOrder.BIG_ENDIAN);
      readFullyAt(channel, meta, offset);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    int magic = meta.getInt();
    if (magic != WalEntryCodec.MAGIC) {
      throw new WalCorruptionException("bad entry magic at " + offset);
    }
    byte version = meta.get();
    if (version != WalEntryCodec.VERSION) {
      throw new WalCorruptionException("bad entry version at " + offset);
    }
    long seq = meta.getLong();
    long ts = meta.getLong();
    long piKey = meta.getLong();
    long recKey = meta.getLong();
    int vTypeLen = Short.toUnsignedInt(meta.getShort());
    int intentLen = Short.toUnsignedInt(meta.getShort());
    int payloadLen = meta.getInt();
    int totalSize = WalEntryCodec.FIXED_HEADER_SIZE + vTypeLen + intentLen + payloadLen;
    if (offset + totalSize > writePosition.get()) {
      throw new WalCorruptionException("entry exceeds writePosition at " + offset);
    }
    return new WalEntryCodec.Header(
        seq,
        Instant.ofEpochMilli(ts),
        piKey == -1L ? null : piKey,
        recKey == -1L ? null : recKey,
        45,
        vTypeLen,
        45 + vTypeLen,
        intentLen,
        45 + vTypeLen + intentLen,
        payloadLen,
        45 + vTypeLen + intentLen + payloadLen,
        totalSize);
  }

  public WalEntry read(long offset) {
    WalEntryCodec.Header h = peekHeader(offset);
    ByteBuffer full;
    try {
      full = ByteBuffer.allocate(h.totalSize()).order(ByteOrder.BIG_ENDIAN);
      readFullyAt(channel, full, offset);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return WalEntryCodec.decode(full, 0);
  }

  /**
   * Force data xuống disk. KHÔNG ghi lại header — header ghi cố định lúc tạo file.
   *
   * <p>Lý do: recovery dùng {@code FileChannel.size()} làm writePosition thật, không cần
   * header.update. Nếu ghi header mỗi fsync, có nguy cơ crash giữa lúc ghi header → header corrupt
   * trên disk. Bỏ ghi header vừa nhanh hơn vừa an toàn hơn.
   */
  public void force() {
    if (closed.get()) return;
    try {
      channel.force(false);
      durablePosition.set(writePosition.get());
    } catch (IOException e) {
      throw new UncheckedIOException("fsync failed for segment " + segmentId, e);
    }
  }

  public void seal() {
    sealed.set(true);
  }

  public boolean isSealed() {
    return sealed.get();
  }

  public long segmentId() {
    return segmentId;
  }

  public Path path() {
    return path;
  }

  public int writePosition() {
    return (int) writePosition.get();
  }

  public long writePositionLong() {
    return writePosition.get();
  }

  public long durablePositionLong() {
    return durablePosition.get();
  }

  public long maxSizeBytes() {
    return maxSizeBytes;
  }

  public boolean isFull(int incoming) {
    return writePosition.get() + incoming > maxSizeBytes;
  }

  public long ageMillis() {
    try {
      return Files.getLastModifiedTime(path).toMillis();
    } catch (IOException e) {
      return 0L;
    }
  }

  @Override
  public void close() {
    if (!closed.compareAndSet(false, true)) return;
    try {
      force();
      channel.close();
    } catch (IOException e) {
      throw new UncheckedIOException("close failed " + path, e);
    }
  }

  public void deleteFile() {
    close();
    try {
      Files.deleteIfExists(path);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  // -------------------------------------------------------------------------
  // Internal IO helpers
  // -------------------------------------------------------------------------

  private static void writeAt(FileChannel ch, ByteBuffer buf, long position) throws IOException {
    long pos = position;
    while (buf.hasRemaining()) {
      pos += ch.write(buf, pos);
    }
  }

  private static void readFullyAt(FileChannel ch, ByteBuffer buf, long position)
      throws IOException {
    long pos = position;
    while (buf.hasRemaining()) {
      int n = ch.read(buf, pos);
      if (n < 0) throw new WalCorruptionException("EOF at " + pos);
      pos += n;
    }
  }

  public static final class SegmentFullException extends RuntimeException {
    public SegmentFullException(long segmentId, long offset, int incoming, long max) {
      super(
          "segment "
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
