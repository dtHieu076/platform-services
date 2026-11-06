package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.segment;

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

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalCorruptionException;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.codec.WalEntryCodec;

/**
 * Segment file append-only, dùng FileChannel positional read/write (KHÔNG mmap).
 *
 * <p>Lý do bỏ mmap: mmap-toàn-bộ-file khiến file tự giãn lên max size trên Linux/macOS ngay khi
 * open, khiến size thực trả về sai sau restart → corruption. FileChannel positional write đảm bảo
 * file size phản ánh đúng dữ liệu đã ghi.
 *
 * <p><b>Format file:</b> {@link WalSegmentHeader} (36 byte) + N entry nối tiếp. Mỗi entry tự định
 * nghĩa độ dài trong metadata của nó — xem {@link WalEntryCodec}. Ghi append-only, đọc positional.
 *
 * <p><b>Thread-safety:</b> không thread-safe ở mức method. Caller (thường là {@code
 * FileChannelWriteAheadLog}) phải đảm bảo serialize append + fsync qua lock riêng.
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

    // ============================================================
    // FACTORY
    // ============================================================

    /**
     * Mở hoặc tạo segment file.
     *
     * <p><b>4 nhánh xử lý:</b>
     *
     * <ol>
     *   <li>File chưa tồn tại → tạo mới + ghi header empty.
     *   <li>File tồn tại nhưng size &lt; {@link WalSegmentHeader#SIZE} → coi như mới, ghi đè
     *       header.
     *   <li>Header là legacy format (WAL cũ không có header) → rename thành {@code .legacy-*} +
     *       tạo mới.
     *   <li>Header corrupt (magic sai, CRC mismatch) → rename thành {@code .corrupt-*} + tạo mới.
     * </ol>
     *
     * <p>Nhánh 3-4 là defensive — thực tế chỉ xảy ra khi upgrade từ version cũ hoặc disk failure.
     * {@code WalRecoveryService} sẽ dọn các file {@code .legacy-*} / {@code .corrupt-*} sau 1 giờ.
     */
    public static WalSegment open(long segmentId, Path path, long maxSizeBytes) {
        Objects.requireNonNull(path, "path");
        try {
            if (!Files.exists(path)) {
                return createNew(segmentId, path, maxSizeBytes);
            }

            FileChannel ch = FileChannel.open(
                    path,
                    StandardOpenOption.READ,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.CREATE);
            long fileSize = ch.size();
            if (fileSize < WalSegmentHeader.SIZE) {
                // File rỗng hoặc quá ngắn — coi như mới, ghi header empty
                return writeFreshHeader(segmentId, path, maxSizeBytes, ch);
            }

            ByteBuffer headerBuf = ByteBuffer.allocate(WalSegmentHeader.SIZE).order(ByteOrder.BIG_ENDIAN);
            readFullyAt(ch, headerBuf, 0);

            if (WalSegmentHeader.isLegacyHeader(headerBuf.array())) {
                return migrateLegacy(segmentId, path, maxSizeBytes, ch);
            }

            WalSegmentHeader header;
            try {
                header = WalSegmentHeader.decode(headerBuf.array());
            } catch (WalCorruptionException e) {
                return recoverCorruptHeader(segmentId, path, maxSizeBytes, ch, e);
            }

            if (header.segmentId() != segmentId) {
                ch.close();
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

    /** Tạo file mới hoàn toàn (chưa tồn tại) + ghi header empty. */
    private static WalSegment createNew(long segmentId, Path path, long maxSizeBytes)
            throws IOException {
        Files.createDirectories(path.getParent());
        FileChannel ch = FileChannel.open(
                path,
                StandardOpenOption.READ,
                StandardOpenOption.WRITE,
                StandardOpenOption.CREATE);
        return writeFreshHeader(segmentId, path, maxSizeBytes, ch);
    }

    /**
     * Ghi header empty vào {@code ch} tại offset 0. Dùng chung cho nhánh tạo mới và phục hồi (sau
     * khi đã rename file cũ thành {@code .legacy-*} / {@code .corrupt-*}).
     */
    private static WalSegment writeFreshHeader(
            long segmentId, Path path, long maxSizeBytes, FileChannel ch) throws IOException {
        WalSegmentHeader header = WalSegmentHeader.empty(segmentId);
        writeAt(ch, ByteBuffer.wrap(header.encode()), 0);
        ch.force(true);
        return new WalSegment(
                segmentId, path, maxSizeBytes, ch, WalSegmentHeader.SIZE, WalSegmentHeader.SIZE);
    }

    /** Rename file legacy thành {@code .legacy-<ts>} rồi tạo file mới với header empty. */
    private static WalSegment migrateLegacy(
            long segmentId, Path path, long maxSizeBytes, FileChannel oldCh) throws IOException {
        oldCh.close();
        Path legacyPath = path.resolveSibling(path.getFileName() + ".legacy-" + System.currentTimeMillis());
        Files.move(path, legacyPath);
        LOG.warn(
                "wal_segment_legacy_detected segmentId={} path={} renamedTo={}",
                segmentId,
                path,
                legacyPath.getFileName());
        return createNew(segmentId, path, maxSizeBytes);
    }

    /**
     * Rename file có header corrupt thành {@code .corrupt-<ts>} rồi tạo file mới.
     *
     * <p>Không recover data — coi như segment rỗng. {@code WalRecoveryService} sẽ xoá các file
     * {@code .corrupt-*} sau 1 giờ.
     */
    private static WalSegment recoverCorruptHeader(
            long segmentId,
            Path path,
            long maxSizeBytes,
            FileChannel oldCh,
            WalCorruptionException cause)
            throws IOException {
        LOG.warn(
                "wal_segment_header_corrupt segmentId={} error={} — rename and recreate",
                segmentId,
                cause.getMessage());
        oldCh.close();
        Path corruptPath = path.resolveSibling(path.getFileName() + ".corrupt-" + System.currentTimeMillis());
        Files.move(path, corruptPath);
        return createNew(segmentId, path, maxSizeBytes);
    }

    // ============================================================
    // APPEND + READ
    // ============================================================

    /**
     * Ghi 1 entry (đã encode bởi {@link WalEntryCodec}) vào segment tại {@code writePosition} hiện
     * tại.
     *
     * @param bytes mảng byte đã encode — caller chịu trách nhiệm gọi {@link WalEntryCodec#encode}
     * @return offset bắt đầu của entry trong file
     * @throws IllegalStateException nếu segment đã sealed hoặc closed
     * @throws SegmentFullException nếu entry không đủ chỗ trong segment hiện tại
     */
    public int append(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        if (sealed.get()) {
            throw new IllegalStateException("segment " + segmentId + " sealed");
        }
        if (closed.get()) {
            throw new IllegalStateException("segment " + segmentId + " closed");
        }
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

    /**
     * Đọc metadata (header) của entry tại {@code offset} mà KHÔNG đọc payload — dùng cho scan
     * nhanh khi recovery.
     *
     * @throws WalCorruptionException nếu magic sai, version sai, hoặc entry vượt quá writePosition
     */
    public WalEntryCodec.Header peekHeader(long offset) {
        if (offset < 0 || offset >= writePosition.get()) {
            throw new IllegalArgumentException("offset out of range: " + offset);
        }
        ByteBuffer meta;
        try {
            meta = ByteBuffer.allocate(WalEntryCodec.METADATA_SIZE).order(ByteOrder.BIG_ENDIAN);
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
        int totalSize = WalEntryCodec.FIXED_OVERHEAD_SIZE + vTypeLen + intentLen + payloadLen;
        if (offset + totalSize > writePosition.get()) {
            throw new WalCorruptionException("entry exceeds writePosition at " + offset);
        }
        int metadataSize = WalEntryCodec.METADATA_SIZE;
        return new WalEntryCodec.Header(
                seq,
                Instant.ofEpochMilli(ts),
                piKey == -1L ? null : piKey,
                recKey == -1L ? null : recKey,
                metadataSize,
                vTypeLen,
                metadataSize + vTypeLen,
                intentLen,
                metadataSize + vTypeLen + intentLen,
                payloadLen,
                metadataSize + vTypeLen + intentLen + payloadLen,
                totalSize);
    }

    /** Đọc hoàn chỉnh 1 entry (kèm payload) tại {@code offset}. */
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

    // ============================================================
    // DURABILITY + LIFECYCLE
    // ============================================================

    /**
     * Force data xuống disk. KHÔNG ghi lại header — header ghi cố định lúc tạo file.
     *
     * <p>Lý do: recovery dùng {@code FileChannel.size()} làm writePosition thật, không cần
     * header.update. Nếu ghi header mỗi fsync, có nguy cơ crash giữa lúc ghi header → header
     * corrupt trên disk. Bỏ ghi header vừa nhanh hơn vừa an toàn hơn.
     *
     * <p>No-op nếu segment đã closed — caller không cần check.
     */
    public void force() {
        if (closed.get()) {
            return;
        }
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

    /**
     * Đóng segment + fsync lần cuối.
     *
     * <p><b>Lưu ý:</b> gọi {@code channel.force(false)} trực tiếp thay vì {@link #force()} — vì
     * {@code force()} có guard {@code closed} và sẽ no-op sau khi {@code closed.set(true)}.
     */
    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            channel.force(false);
            channel.close();
        } catch (IOException e) {
            throw new UncheckedIOException("close failed " + path, e);
        }
    }

    /** Đóng segment rồi xoá file vật lý — dùng khi trim segment cũ sau checkpoint. */
    public void deleteFile() {
        close();
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ============================================================
    // QUERY
    // ============================================================

    public long segmentId() {
        return segmentId;
    }

    /** Vị trí ghi kế tiếp (byte offset từ đầu file) — luôn {@code >= WalSegmentHeader.SIZE}. */
    public long writePosition() {
        return writePosition.get();
    }

    /** {@code true} nếu append thêm {@code incoming} byte sẽ vượt {@code maxSizeBytes}. */
    public boolean isFull(int incoming) {
        return writePosition.get() + incoming > maxSizeBytes;
    }

    /**
     * Thời điểm file được sửa lần cuối (epoch millis) — dùng cho {@code lastActivityAt()} ở tầng
     * WAL.
     */
    public long lastModifiedMillis() {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            return 0L;
        }
    }

    // ============================================================
    // INTERNAL IO HELPERS
    // ============================================================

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
            if (n < 0) {
                throw new WalCorruptionException("EOF at " + pos);
            }
            pos += n;
        }
    }

    // ============================================================
    // EXCEPTION
    // ============================================================

    /** Segment hiện tại không còn đủ chỗ cho entry sắp ghi. */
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

    public static void truncateFile(Path path, long size) {
        try (FileChannel ch = FileChannel.open(path, StandardOpenOption.WRITE)) {
            ch.truncate(size);
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Cannot truncate segment " + path + " to " + size, e);
        }
    }
}