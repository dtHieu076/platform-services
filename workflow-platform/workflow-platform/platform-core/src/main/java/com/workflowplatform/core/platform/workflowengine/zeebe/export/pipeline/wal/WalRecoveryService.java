package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Quét thư mục WAL lúc startup để:
 *
 * <ul>
 *   <li>Liệt kê các segment hiện có, sắp xếp theo segmentId.
 *   <li>Rebuild {@link WalIndex} bằng cách đọc tuần tự từng segment.
 *   <li>Trim phần tail bị corrupt (crash giữa lúc ghi) — segment tail bị cắt ngắn tại entry cuối
 *       cùng valid.
 * </ul>
 *
 * <p><b>Chiến lược:</b> scan từ segment có id nhỏ nhất, đọc entry-by-entry. Khi gặp corruption,
 * dừng lại, cắt segment tail về offset cuối cùng valid, xóa các segment sau đó. Đây là "prefix
 * recovery" — chỉ giữ lại phần prefix liên tục của log.
 */
@Service
public class WalRecoveryService {

  private static final Logger LOG = LoggerFactory.getLogger(WalRecoveryService.class);
  private static final String SEGMENT_PREFIX = "segment-";
  private static final String SEGMENT_SUFFIX = ".wal";

  private final WalConfig config;

  public WalRecoveryService(WalConfig config) {
    this.config = config;
  }

  /**
   * Quét toàn bộ WAL và rebuild index.
   *
   * @return {@link ScanResult} chứa danh sách segment valid + index đã rebuild + sequence cuối
   *     cùng.
   */
  public ScanResult scanAndRecover() {
    Path dir = config.dir();
    try {
      Files.createDirectories(dir);
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot create WAL directory " + dir, e);
    }

    List<SegmentFile> segmentFiles = listSegments(dir);
    LOG.info("wal_recovery_start dir={} segmentCount={}", dir, segmentFiles.size());

    if (segmentFiles.isEmpty()) {
      LOG.info("wal_recovery_completed_empty");
      return new ScanResult(new WalIndex(), List.of(), 0L, List.of());
    }

    WalIndex index = new WalIndex();
    List<WalSegment> validSegments = new ArrayList<>();
    long lastSequence = 0L;
    boolean corruptionFound = false;
    List<Long> segmentsToDelete = new ArrayList<>();

    for (int i = 0; i < segmentFiles.size(); i++) {
      SegmentFile sf = segmentFiles.get(i);
      WalSegment segment = WalSegment.open(sf.id(), sf.path(), config.segmentSizeBytes());

      ScanOutcome outcome = scanSegment(segment, index, lastSequence);
      lastSequence = outcome.lastValidSequence();

      if (outcome.corrupted()) {
        corruptionFound = true;
        LOG.warn(
            "wal_recovery_corruption_detected segmentId={} validEntries={} reason={}",
            sf.id(),
            outcome.validEntries(),
            outcome.corruptionReason());
        // Cắt tại entry cuối cùng valid — segment đã bị trim xuống
        // Do MappedByteBuffer không dễ truncate, ta đánh dấu segment là sealed
        // và ghi lại kích thước hợp lệ bằng cách tạo marker file.
        segment.seal();
        validSegments.add(segment);

        // Xóa các segment tiếp theo (sau điểm corrupt)
        for (int j = i + 1; j < segmentFiles.size(); j++) {
          segmentsToDelete.add(segmentFiles.get(j).id());
        }
        break;
      }

      validSegments.add(segment);
    }

    for (Long sid : segmentsToDelete) {
      Path p = segmentPath(dir, sid);
      try {
        Files.deleteIfExists(p);
        LOG.info("wal_recovery_deleted_corrupt_tail segmentId={}", sid);
      } catch (IOException e) {
        LOG.warn("wal_recovery_delete_failed segmentId={} error={}", sid, e.getMessage());
      }
    }

    LOG.info(
        "wal_recovery_completed segments={} lastSequence={} corruptionFound={}",
        validSegments.size(),
        lastSequence,
        corruptionFound);

    return new ScanResult(index, validSegments, lastSequence, segmentsToDelete);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private List<SegmentFile> listSegments(Path dir) {
    try (Stream<Path> stream = Files.list(dir)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(p -> p.getFileName().toString().startsWith(SEGMENT_PREFIX))
          .filter(p -> p.getFileName().toString().endsWith(SEGMENT_SUFFIX))
          .map(p -> new SegmentFile(parseSegmentId(p), p))
          .sorted(Comparator.comparingLong(SegmentFile::id))
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot list WAL directory " + dir, e);
    }
  }

  private long parseSegmentId(Path p) {
    String name = p.getFileName().toString();
    String core = name.substring(SEGMENT_PREFIX.length(), name.length() - SEGMENT_SUFFIX.length());
    try {
      return Long.parseLong(core);
    } catch (NumberFormatException e) {
      throw new IllegalStateException("Invalid segment filename: " + name, e);
    }
  }

  private Path segmentPath(Path dir, long id) {
    return dir.resolve(SEGMENT_PREFIX + String.format("%016d", id) + SEGMENT_SUFFIX);
  }

  /** Scan một segment, bổ sung entry vào index. Dừng ngay khi gặp corruption. */
  private ScanOutcome scanSegment(WalSegment segment, WalIndex index, long lastSequence) {
    int offset = 0;
    int writeLimit = segment.writePosition();
    int validEntries = 0;
    long lastValidSeq = lastSequence;

    while (offset < writeLimit) {
      try {
        WalEntryCodec.Header header = segment.peekHeader(offset);
        if (header.totalSize() <= 0 || offset + header.totalSize() > writeLimit) {
          // Entry vượt quá vùng đã ghi — có thể do crash giữa chừng
          return new ScanOutcome(lastValidSeq, validEntries, true, "entry_exceeds_write_limit");
        }
        // Validate CRC bằng cách đọc full entry
        WalEntry entry = segment.read(offset);
        if (entry.sequence() != lastValidSeq + 1) {
          // Sequence gap — có thể do segment rotation hoặc corrupt
          if (entry.sequence() <= lastValidSeq) {
            return new ScanOutcome(
                lastValidSeq, validEntries, true, "sequence_regression:" + entry.sequence());
          }
          // Gap nhỏ do rotation — chấp nhận bỏ qua
        }
        index.put(entry.sequence(), segment.segmentId(), offset);
        lastValidSeq = entry.sequence();
        validEntries++;
        offset += header.totalSize();
      } catch (WalCorruptionException e) {
        return new ScanOutcome(lastValidSeq, validEntries, true, e.getMessage());
      } catch (RuntimeException e) {
        return new ScanOutcome(
            lastValidSeq, validEntries, true, "unexpected:" + e.getClass().getSimpleName());
      }
    }

    segment.seal();
    return new ScanOutcome(lastValidSeq, validEntries, false, null);
  }

  // ============================================================
  // RESULT TYPES
  // ============================================================

  /** Kết quả scan toàn bộ WAL. */
  public record ScanResult(
      WalIndex index,
      List<WalSegment> validSegments,
      long lastSequence,
      List<Long> deletedSegments) {

    public ScanResult {
      validSegments = List.copyOf(validSegments);
      deletedSegments = List.copyOf(deletedSegments);
    }

    public boolean hasSegments() {
      return !validSegments.isEmpty();
    }
  }

  private record SegmentFile(long id, Path path) {}

  private record ScanOutcome(
      long lastValidSequence, int validEntries, boolean corrupted, String corruptionReason) {}
}
