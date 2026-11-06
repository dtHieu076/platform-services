package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.recovery;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalCorruptionException;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.codec.WalEntryCodec;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.config.WalConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.index.WalIndex;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.segment.WalSegment;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.segment.WalSegmentHeader;

/**
 * Quét thư mục WAL lúc startup để:
 *
 * <ol>
 *   <li>Rebuild {@link WalIndex} từ các segment file có sẵn.
 *   <li>Phát hiện corruption (magic sai, CRC mismatch, sequence regression) và truncate segment.
 *   <li>Xoá segment rác (legacy/corrupt) quá 1 giờ.
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class WalRecoveryService {

    private static final Logger LOG = LoggerFactory.getLogger(WalRecoveryService.class);
    private static final String SEGMENT_PREFIX = "segment-";
    private static final String SEGMENT_SUFFIX = ".wal";

    private final WalConfig config;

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

        cleanupOrphanedFiles(dir);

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
                        "wal_recovery_corruption_detected segmentId={} validEntries={} reason={} truncateAt={}",
                        sf.id(),
                        outcome.validEntries(),
                        outcome.corruptionReason(),
                        outcome.lastValidOffset());
                segment.seal();
                // Truncate file về cuối entry valid cuối cùng — bỏ nửa record bị crash
                try {
                    WalSegment.truncateFile(sf.path(), outcome.lastValidOffset());
                } catch (RuntimeException e) {
                    LOG.warn("wal_recovery_truncate_failed segmentId={} error={}", sf.id(), e.getMessage());
                }
                validSegments.add(segment);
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
        long writeLimit = segment.writePosition();
        if (writeLimit <= WalSegmentHeader.SIZE) {
            segment.seal();
            return new ScanOutcome(lastSequence, 0, false, null, WalSegmentHeader.SIZE);
        }
        long offset = WalSegmentHeader.SIZE;
        int validEntries = 0;
        long lastValidSeq = lastSequence;

        while (offset < writeLimit) {
            try {
                WalEntryCodec.Header header = segment.peekHeader(offset);
                if (header.totalSize() <= 0 || offset + header.totalSize() > writeLimit) {
                    return new ScanOutcome(
                            lastValidSeq, validEntries, true, "entry_exceeds_write_limit", offset);
                }
                WalEntry entry = segment.read(offset);
                if (entry.sequence() <= lastValidSeq) {
                    return new ScanOutcome(
                            lastValidSeq, validEntries, true, "sequence_regression:" + entry.sequence(), offset);
                }
                index.put(entry.sequence(), segment.segmentId(), (int) offset);
                lastValidSeq = entry.sequence();
                validEntries++;
                offset += header.totalSize();
            } catch (WalCorruptionException e) {
                return new ScanOutcome(lastValidSeq, validEntries, true, e.getMessage(), offset);
            } catch (RuntimeException e) {
                return new ScanOutcome(
                        lastValidSeq, validEntries, true, "unexpected:" + e.getClass().getSimpleName(), offset);
            }
        }

        segment.seal();
        return new ScanOutcome(lastValidSeq, validEntries, false, null, offset);
    }

    // ============================================================
    // CLEANUP — xoá file .legacy-* / .corrupt-* cũ hơn ngưỡng
    // ============================================================

    private static final Duration ORPHAN_RETENTION = Duration.ofHours(1);

    private void cleanupOrphanedFiles(Path dir) {
        try (Stream<Path> stream = Files.list(dir)) {
            List<Path> orphans = stream
                    .filter(Files::isRegularFile)
                    .filter(
                            p -> {
                                String n = p.getFileName().toString();
                                return n.contains(".legacy-") || n.contains(".corrupt-");
                            })
                    .filter(
                            p -> {
                                try {
                                    return Files.getLastModifiedTime(p)
                                            .toInstant()
                                            .isBefore(Instant.now().minus(ORPHAN_RETENTION));
                                } catch (IOException e) {
                                    return false;
                                }
                            })
                    .toList();

            for (Path p : orphans) {
                try {
                    Files.deleteIfExists(p);
                    LOG.info("wal_orphan_deleted path={}", p.getFileName());
                } catch (IOException e) {
                    LOG.warn("wal_orphan_delete_failed path={} error={}", p.getFileName(), e.getMessage());
                }
            }

            if (!orphans.isEmpty()) {
                LOG.info("wal_orphan_cleanup_done count={} retentionHours=1", orphans.size());
            }
        } catch (IOException e) {
            LOG.warn("wal_orphan_cleanup_list_failed dir={} error={}", dir, e.getMessage());
        }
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

    private record SegmentFile(long id, Path path) {
    }

    private record ScanOutcome(
            long lastValidSequence,
            int validEntries,
            boolean corrupted,
            String corruptionReason,
            long lastValidOffset) {
    }
}
