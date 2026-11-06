package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.ProjectionPendingEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.TimelinePendingEntry;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.rocksdb.ColumnFamilyDescriptor;
import org.rocksdb.ColumnFamilyHandle;
import org.rocksdb.ColumnFamilyOptions;
import org.rocksdb.CompressionType;
import org.rocksdb.DBOptions;
import org.rocksdb.FlushOptions;
import org.rocksdb.RocksDB;
import org.rocksdb.RocksDBException;
import org.rocksdb.WriteBatch;
import org.rocksdb.WriteOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PShardStateStore implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(PShardStateStore.class);
    private static final long ROCKSDB_WAL_TTL_SECONDS = 3600L;
    private static final String ESTIMATE_NUM_KEYS_PROPERTY = "rocksdb.estimate-num-keys";

    static {
        RocksDB.loadLibrary();
    }

    private final int pShardId;
    private final RocksDB db;
    private final Map<KeySpace, ColumnFamilyHandle> handles;
    private final ObjectMapper mapper;
    private final StateCache cache;

    private PShardStateStore(
            int pShardId,
            RocksDB db,
            Map<KeySpace, ColumnFamilyHandle> handles,
            ObjectMapper mapper,
            StateCache cache) {
        this.pShardId = pShardId;
        this.db = db;
        this.handles = handles;
        this.mapper = mapper;
        this.cache = cache;
    }

    public static PShardStateStore open(
            Path stateRoot, int pShardId, ObjectMapper mapper, StateCache cache) {
        try {
            Path dbPath = stateRoot.resolve("pShard-" + pShardId);
            Files.createDirectories(dbPath);

            ColumnFamilyOptions cfOpts = new ColumnFamilyOptions()
                    .setCompressionType(CompressionType.LZ4_COMPRESSION)
                    .setLevelCompactionDynamicLevelBytes(true)
                    .setWriteBufferSize(64L * 1024 * 1024)
                    .setMaxWriteBufferNumber(4)
                    .setOptimizeFiltersForHits(true);

            ColumnFamilyOptions cpCfOpts = new ColumnFamilyOptions()
                    .setCompressionType(CompressionType.NO_COMPRESSION)
                    .setWriteBufferSize(4L * 1024 * 1024);

            DBOptions dbOpts = new DBOptions()
                    .setCreateIfMissing(true)
                    .setCreateMissingColumnFamilies(true)
                    .setMaxBackgroundJobs(4)
                    .setMaxTotalWalSize(512L * 1024 * 1024)
                    .setWalTtlSeconds(ROCKSDB_WAL_TTL_SECONDS)
                    .setUseFsync(true)
                    .setBytesPerSync(1024 * 1024);

            List<ColumnFamilyDescriptor> descs = new ArrayList<>();
            descs.add(new ColumnFamilyDescriptor(RocksDB.DEFAULT_COLUMN_FAMILY, cfOpts));
            for (KeySpace ks : KeySpace.values()) {
                descs.add(
                        new ColumnFamilyDescriptor(
                                ks.cfName().getBytes(StandardCharsets.UTF_8),
                                ks == KeySpace.CHECKPOINT ? cpCfOpts : cfOpts));
            }

            List<ColumnFamilyHandle> cfHandles = new ArrayList<>();
            RocksDB rocks = RocksDB.open(dbOpts, dbPath.toString(), descs, cfHandles);

            Map<KeySpace, ColumnFamilyHandle> map = new EnumMap<>(KeySpace.class);
            Map<String, Integer> nameToIndex = new HashMap<>();
            for (int i = 0; i < descs.size(); i++) {
                nameToIndex.put(new String(descs.get(i).getName(), StandardCharsets.UTF_8), i);
            }
            for (KeySpace ks : KeySpace.values()) {
                Integer idx = nameToIndex.get(ks.cfName());
                if (idx == null) {
                    throw new IllegalStateException(
                            "ColumnFamily missing for KeySpace=" + ks + " cf=" + ks.cfName());
                }
                map.put(ks, cfHandles.get(idx));
            }

            LOG.info("rocksdb_opened pShardId={} path={}", pShardId, dbPath);
            return new PShardStateStore(pShardId, rocks, map, mapper, cache);
        } catch (IOException | RocksDBException e) {
            throw new IllegalStateException("Cannot open RocksDB for pShard " + pShardId, e);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(KeySpace ks, long key, Class<T> type) {
        Optional<Object> cached = cache.get(ks, key);
        if (cached.isPresent()) {
            return Optional.of((T) cached.get());
        }

        try {
            byte[] v = db.get(handles.get(ks), longKey(key));
            if (v == null)
                return Optional.empty();
            T value = mapper.readValue(v, type);
            cache.put(ks, key, value);
            return Optional.of(value);
        } catch (RocksDBException | IOException e) {
            throw new IllegalStateException("RocksDB get ks=" + ks + " key=" + key, e);
        }
    }

    public long lastProcessedSequence(int vShardId) {
        try {
            byte[] v = db.get(handles.get(KeySpace.CHECKPOINT), intKey(vShardId));
            return v == null ? 0L : ByteBuffer.wrap(v).order(ByteOrder.BIG_ENDIAN).getLong();
        } catch (RocksDBException e) {
            throw new IllegalStateException("Read checkpoint failed vShardId=" + vShardId, e);
        }
    }

    public Map<Integer, Long> allCheckpoints() {
        Map<Integer, Long> result = new TreeMap<>();
        try (var it = db.newIterator(handles.get(KeySpace.CHECKPOINT))) {
            for (it.seekToFirst(); it.isValid(); it.next()) {
                int vShardId = ByteBuffer.wrap(it.key()).order(ByteOrder.BIG_ENDIAN).getInt();
                long seq = ByteBuffer.wrap(it.value()).order(ByteOrder.BIG_ENDIAN).getLong();
                result.put(vShardId, seq);
            }
        }
        return result;
    }

    public void putProjectionPending(ProjectionPendingEntry entry, WriteBatch batch) {
        try {
            byte[] key = entry.compositeKey();
            byte[] value = serialize(new PendingValue(entry.valueType(), entry.entityKey()));
            batch.put(handles.get(KeySpace.PROJECTION_PENDING), key, value);
        } catch (RocksDBException e) {
            throw new IllegalStateException(
                    "Failed to put projection-pending seq="
                            + entry.sequence()
                            + " entityKey="
                            + entry.entityKey(),
                    e);
        }
    }

    public List<ProjectionPendingEntry> scanProjectionPending(int limit) {
        if (limit <= 0)
            return List.of();
        List<ProjectionPendingEntry> out = new ArrayList<>(Math.min(limit, 256));
        try (var it = db.newIterator(handles.get(KeySpace.PROJECTION_PENDING))) {
            for (it.seekToFirst(); it.isValid() && out.size() < limit; it.next()) {
                byte[] k = it.key();
                if (k.length < 16) {
                    LOG.warn("projection_pending_key_too_short length={}", k.length);
                    continue;
                }
                ByteBuffer buf = ByteBuffer.wrap(k).order(ByteOrder.BIG_ENDIAN);
                long seq = buf.getLong();
                long entityKey = buf.getLong();
                PendingValue v = mapper.readValue(it.value(), PendingValue.class);
                out.add(new ProjectionPendingEntry(seq, v.valueType(), entityKey));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to scan projection-pending", e);
        }
        return out;
    }

    /** Xóa các entry pending sau khi UPSERT thành công. */
    public void deleteProjectionPending(List<ProjectionPendingEntry> entries) {
        if (entries == null || entries.isEmpty())
            return;
        try (WriteBatch batch = new WriteBatch();
                WriteOptions opts = new WriteOptions().setSync(false)) {
            for (ProjectionPendingEntry entry : entries) {
                batch.delete(handles.get(KeySpace.PROJECTION_PENDING), entry.compositeKey());
            }
            db.write(opts, batch);
        } catch (RocksDBException e) {
            throw new IllegalStateException("Failed to delete projection-pending", e);
        }
    }

    public long projectionPendingCount() {
        return estimateNumKeys(KeySpace.PROJECTION_PENDING);
    }

    public void putTimelinePending(
            long sequence, long processInstanceIdHash, String payloadJson, WriteBatch batch) {
        try {
            byte[] key = ByteBuffer.allocate(16)
                    .order(ByteOrder.BIG_ENDIAN)
                    .putLong(sequence)
                    .putLong(processInstanceIdHash)
                    .array();
            byte[] value = payloadJson.getBytes(StandardCharsets.UTF_8);
            batch.put(handles.get(KeySpace.TIMELINE_PENDING), key, value);
        } catch (RocksDBException e) {
            throw new IllegalStateException("Failed to put timeline-pending seq=" + sequence, e);
        }
    }

    public List<TimelinePendingEntry> scanTimelinePending(int limit) {
        if (limit <= 0)
            return List.of();
        List<TimelinePendingEntry> out = new ArrayList<>(Math.min(limit, 256));
        try (var it = db.newIterator(handles.get(KeySpace.TIMELINE_PENDING))) {
            for (it.seekToFirst(); it.isValid() && out.size() < limit; it.next()) {
                byte[] k = it.key();
                if (k.length < 16)
                    continue;
                ByteBuffer buf = ByteBuffer.wrap(k).order(ByteOrder.BIG_ENDIAN);
                long seq = buf.getLong();
                long piHash = buf.getLong();
                String payload = new String(it.value(), StandardCharsets.UTF_8);
                out.add(new TimelinePendingEntry(seq, piHash, payload));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to scan timeline-pending", e);
        }
        return out;
    }

    public void deleteTimelinePending(List<TimelinePendingEntry> entries) {
        if (entries == null || entries.isEmpty())
            return;
        try (WriteBatch batch = new WriteBatch();
                WriteOptions opts = new WriteOptions().setSync(false)) {
            for (TimelinePendingEntry e : entries) {
                byte[] key = ByteBuffer.allocate(16)
                        .order(ByteOrder.BIG_ENDIAN)
                        .putLong(e.sequence())
                        .putLong(e.processInstanceIdHash())
                        .array();
                batch.delete(handles.get(KeySpace.TIMELINE_PENDING), key);
            }
            db.write(opts, batch);
        } catch (RocksDBException ex) {
            throw new IllegalStateException("Failed to delete timeline-pending", ex);
        }
    }

    public long timelinePendingCount() {
        return estimateNumKeys(KeySpace.TIMELINE_PENDING);
    }

    public void scanVariablesForInstance(long piKey, VariableVisitor visitor) {
        byte[] prefix = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putLong(piKey).array();
        try (var it = db.newIterator(handles.get(KeySpace.VARIABLE))) {
            it.seek(prefix); // ← jump thẳng đến đầu prefix range
            while (it.isValid()) {
                byte[] k = it.key();
                if (k.length < 8) {
                    // Defensive: key malformed — skip thay vì break (dù hiếm khi xảy ra)
                    it.next();
                    continue;
                }
                long keyPiKey = ByteBuffer.wrap(k, 0, 8).order(ByteOrder.BIG_ENDIAN).getLong();
                if (keyPiKey != piKey)
                    break; // ra khỏi prefix range → dừng
                try {
                    var state = mapper.readValue(
                            it.value(),
                            com.workflowplatform.core.processinstance.pipeline.VariableState.class);
                    visitor.visit(state);
                } catch (Exception ex) {
                    LOG.warn("variable_state_decode_failed key={} error={}", keyPiKey, ex.getMessage());
                }
                it.next();
            }
        }
    }

    public WriteBatch newBatch() {
        return new WriteBatch();
    }

    public void write(WriteBatch batch) {
        try (WriteOptions opts = new WriteOptions().setSync(false)) {
            db.write(opts, batch);
        } catch (RocksDBException e) {
            throw new IllegalStateException("RocksDB write failed pShardId=" + pShardId, e);
        }
    }

    public void put(KeySpace ks, long key, Object value, WriteBatch batch) {
        byte[] bytes = serialize(value);
        try {
            batch.put(handles.get(ks), longKey(key), bytes);
        } catch (RocksDBException e) {
            throw new IllegalStateException("Failed to put ks=" + ks + " key=" + key, e);
        }
        cache.put(ks, key, value);
    }

    public void putRaw(KeySpace ks, byte[] rawKey, Object value, WriteBatch batch) {
        byte[] bytes = serialize(value);
        try {
            batch.put(handles.get(ks), rawKey, bytes);
        } catch (RocksDBException e) {
            throw new IllegalStateException("Failed to put ks=" + ks, e);
        }
        cache.putRaw(ks, rawKey, value);
    }

    /** Xóa cache — gọi khi batch commit fail. */
    public void invalidateCache() {
        cache.clear();
    }

    /** Thống kê cache (nếu enabled). */
    public StateCache cacheStats() {
        return cache;
    }

    public byte[] serialize(Object value) {
        try {
            return mapper.writeValueAsBytes(value);
        } catch (IOException e) {
            throw new IllegalStateException("Serialize failed: " + value.getClass(), e);
        }
    }

    public void flush() {
        try (FlushOptions fo = new FlushOptions().setWaitForFlush(true)) {
            db.flush(fo);
        } catch (RocksDBException e) {
            throw new IllegalStateException("RocksDB flush failed pShardId=" + pShardId, e);
        }
    }

    @Override
    public void close() {
        try {
            flush();
            handles.values().forEach(ColumnFamilyHandle::close);
            db.close();
            LOG.info("rocksdb_closed pShardId={}", pShardId);
        } catch (RuntimeException e) {
            LOG.warn("rocksdb_close_failed pShardId={} error={}", pShardId, e.getMessage());
        }
    }

    public int pShardId() {
        return pShardId;
    }

    public ColumnFamilyHandle cf(KeySpace ks) {
        return handles.get(ks);
    }

    private long estimateNumKeys(KeySpace ks) {
        try {
            String v = db.getProperty(handles.get(ks), ESTIMATE_NUM_KEYS_PROPERTY);
            if (v != null) {
                return Long.parseLong(v.trim());
            }
        } catch (RocksDBException | NumberFormatException e) {
            LOG.debug("rocksdb_estimate_num_keys_failed ks={} error={}", ks, e.getMessage());
        }
        return 0L;
    }

    @FunctionalInterface
    public interface VariableVisitor {
        void visit(com.workflowplatform.core.processinstance.pipeline.VariableState state);
    }

    private record PendingValue(String valueType, long entityKey) {
    }

    private static byte[] longKey(long k) {
        return ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putLong(k).array();
    }

    private static byte[] intKey(int k) {
        return ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(k).array();
    }
}