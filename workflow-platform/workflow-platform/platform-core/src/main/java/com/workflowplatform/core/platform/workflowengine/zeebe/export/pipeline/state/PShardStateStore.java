package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.ProjectionPendingEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.TimelinePendingEntry;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;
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

/** RocksDB cho một physical shard. Key = 8-byte big-endian long. Value = JSON (Jackson). */
public final class PShardStateStore implements AutoCloseable {

  private static final Logger LOG = LoggerFactory.getLogger(PShardStateStore.class);
  private static final long ROCKSDB_WAL_TTL_SECONDS = 3600L;

  static {
    RocksDB.loadLibrary();
  }

  private final int pShardId;
  private final RocksDB db;
  private final Map<KeySpace, ColumnFamilyHandle> handles;
  private final ObjectMapper mapper;
  private final StateCache cache; // ← NEW
  private final AtomicLong writeCount = new AtomicLong();
  private final AtomicLong writeNanos = new AtomicLong();

  private PShardStateStore(
      int pShardId,
      RocksDB db,
      Map<KeySpace, ColumnFamilyHandle> handles,
      ObjectMapper mapper,
      StateCache cache) { // ← NEW param
    this.pShardId = pShardId;
    this.db = db;
    this.handles = handles;
    this.mapper = mapper;
    this.cache = cache;
  }

  // ============================================================
  // FACTORY
  // ============================================================

  public static PShardStateStore open(
      Path stateRoot, int pShardId, ObjectMapper mapper, StateCache cache) { // ← NEW param
    try {
      Path dbPath = stateRoot.resolve("pShard-" + pShardId);
      Files.createDirectories(dbPath);

      ColumnFamilyOptions cfOpts =
          new ColumnFamilyOptions()
              .setCompressionType(CompressionType.LZ4_COMPRESSION)
              .setLevelCompactionDynamicLevelBytes(true)
              .setWriteBufferSize(64L * 1024 * 1024)
              .setMaxWriteBufferNumber(4)
              .setOptimizeFiltersForHits(true);

      ColumnFamilyOptions cpCfOpts =
          new ColumnFamilyOptions()
              .setCompressionType(CompressionType.NO_COMPRESSION)
              .setWriteBufferSize(4L * 1024 * 1024);

      DBOptions dbOpts =
          new DBOptions()
              .setCreateIfMissing(true)
              .setCreateMissingColumnFamilies(true)
              .setMaxBackgroundJobs(4)
              .setMaxTotalWalSize(512L * 1024 * 1024)
              .setWalTtlSeconds(ROCKSDB_WAL_TTL_SECONDS)
              .setUseFsync(false)
              .setBytesPerSync(1024 * 1024);

      List<ColumnFamilyDescriptor> descs = new ArrayList<>();
      descs.add(new ColumnFamilyDescriptor(RocksDB.DEFAULT_COLUMN_FAMILY, cfOpts));
      for (KeySpace ks : KeySpace.values()) {
        descs.add(
            new ColumnFamilyDescriptor(
                ks.cfName().getBytes(), ks == KeySpace.CHECKPOINT ? cpCfOpts : cfOpts));
      }

      List<ColumnFamilyHandle> cfHandles = new ArrayList<>();
      RocksDB rocks = RocksDB.open(dbOpts, dbPath.toString(), descs, cfHandles);

      Map<KeySpace, ColumnFamilyHandle> map = new EnumMap<>(KeySpace.class);
      for (int i = 0; i < KeySpace.values().length; i++) {
        map.put(KeySpace.values()[i], cfHandles.get(i + 1));
      }

      LOG.info("rocksdb_opened pShardId={} path={}", pShardId, dbPath);
      return new PShardStateStore(pShardId, rocks, map, mapper, cache);
    } catch (IOException | RocksDBException e) {
      throw new IllegalStateException("Cannot open RocksDB for pShard " + pShardId, e);
    }
  }

  // ============================================================
  // READ
  // ============================================================

  /**
   * Đọc state — cache-aside.
   *
   * <p>Cache hit → trả luôn (~200ns). Miss → đọc RocksDB (~30–80µs), populate cache.
   */
  @SuppressWarnings("unchecked")
  public <T> Optional<T> get(KeySpace ks, long key, Class<T> type) {
    // 1. Cache hit?
    Optional<Object> cached = cache.get(ks, key);
    if (cached.isPresent()) {
      return Optional.of((T) cached.get());
    }

    // 2. RocksDB read
    try {
      byte[] v = db.get(handles.get(ks), longKey(key));
      if (v == null) return Optional.empty();
      T value = mapper.readValue(v, type);
      cache.put(ks, key, value); // ← populate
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

  /**
   * Ghi 1 projection-pending entry vào WriteBatch.
   *
   * <p>Key = composite {@code [8-byte sequence][8-byte entityKey]} — cho phép 1 sequence sinh nhiều
   * pending entry (cho instance + cho element) mà không đè nhau.
   */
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

  /**
   * Scan tối đa {@code limit} entry pending, theo thứ tự composite key (sequence rồi entityKey).
   *
   * <p>Đọc từ CF PROJECTION_PENDING, không xóa. Caller phải gọi {@link
   * #deleteProjectionPending(java.util.List)} sau khi UPSERT PG thành công.
   */
  public List<ProjectionPendingEntry> scanProjectionPending(int limit) {
    if (limit <= 0) return List.of();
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
    if (entries == null || entries.isEmpty()) return;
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

  /** Số entry pending hiện tại — dùng cho metrics/health. */
  public long projectionPendingCount() {
    long count = 0L;
    try (var it = db.newIterator(handles.get(KeySpace.PROJECTION_PENDING))) {
      for (it.seekToFirst(); it.isValid(); it.next()) count++;
    }
    return count;
  }

  /**
   * Ghi 1 timeline-pending entry vào WriteBatch. Composite key giống PROJECTION_PENDING: [8-byte
   * sequence][8-byte entityKey] để 1 sequence có thể sinh nhiều entry.
   */
  public void putTimelinePending(
      long sequence, long processInstanceIdHash, String payloadJson, WriteBatch batch) {
    try {
      byte[] key =
          ByteBuffer.allocate(16)
              .order(ByteOrder.BIG_ENDIAN)
              .putLong(sequence)
              .putLong(processInstanceIdHash)
              .array();
      byte[] value = payloadJson.getBytes(java.nio.charset.StandardCharsets.UTF_8);
      batch.put(handles.get(KeySpace.TIMELINE_PENDING), key, value);
    } catch (RocksDBException e) {
      throw new IllegalStateException("Failed to put timeline-pending seq=" + sequence, e);
    }
  }

  /** Scan tối đa {@code limit} entry timeline-pending theo thứ tự composite key. */
  public List<TimelinePendingEntry> scanTimelinePending(int limit) {
    if (limit <= 0) return List.of();
    List<TimelinePendingEntry> out = new ArrayList<>(Math.min(limit, 256));
    try (var it = db.newIterator(handles.get(KeySpace.TIMELINE_PENDING))) {
      for (it.seekToFirst(); it.isValid() && out.size() < limit; it.next()) {
        byte[] k = it.key();
        if (k.length < 16) continue;
        ByteBuffer buf = ByteBuffer.wrap(k).order(ByteOrder.BIG_ENDIAN);
        long seq = buf.getLong();
        long piHash = buf.getLong();
        String payload = new String(it.value(), java.nio.charset.StandardCharsets.UTF_8);
        out.add(new TimelinePendingEntry(seq, piHash, payload));
      }
    } catch (Exception e) {
      throw new IllegalStateException("Failed to scan timeline-pending", e);
    }
    return out;
  }

  public void deleteTimelinePending(List<TimelinePendingEntry> entries) {
    if (entries == null || entries.isEmpty()) return;
    try (WriteBatch batch = new WriteBatch();
        WriteOptions opts = new WriteOptions().setSync(false)) {
      for (TimelinePendingEntry e : entries) {
        byte[] key =
            ByteBuffer.allocate(16)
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
    long count = 0L;
    try (var it = db.newIterator(handles.get(KeySpace.TIMELINE_PENDING))) {
      for (it.seekToFirst(); it.isValid(); it.next()) count++;
    }
    return count;
  }

  private record PendingValue(String valueType, long entityKey) {}

  // ============================================================
  // WRITE
  // ============================================================

  public WriteBatch newBatch() {
    return new WriteBatch();
  }

  public void write(WriteBatch batch) {
    long start = System.nanoTime();
    try (WriteOptions opts = new WriteOptions().setSync(false)) {
      db.write(opts, batch);
    } catch (RocksDBException e) {
      throw new IllegalStateException("RocksDB write failed pShardId=" + pShardId, e);
    } finally {
      writeCount.incrementAndGet();
      writeNanos.addAndGet(System.nanoTime() - start);
    }
  }

  /**
   * Write-through: ghi state vào cả cache và WriteBatch.
   *
   * <p>Reducer phải dùng method này thay vì gọi {@code batch.put()} trực tiếp. Nhờ đó:
   *
   * <ul>
   *   <li>Trong cùng batch, các reducer khác đọc được state mới nhất từ cache.
   *   <li>Sau commit, cache đã đồng bộ với RocksDB.
   * </ul>
   */
  public void put(KeySpace ks, long key, Object value, WriteBatch batch) {
    byte[] bytes = serialize(value);
    try {
      batch.put(handles.get(ks), longKey(key), bytes);
    } catch (RocksDBException e) {
      throw new IllegalStateException("Failed to put ks=" + ks + " key=" + key, e);
    }
    cache.put(ks, key, value); // ← update cache ngay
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

  // ============================================================
  // SNAPSHOT + CLOSE
  // ============================================================

  public void flush() {
    try (FlushOptions fo = new FlushOptions().setWaitForFlush(true)) {
      db.flush(fo);
    } catch (RocksDBException e) {
      throw new IllegalStateException("RocksDB flush failed pShardId=" + pShardId, e);
    }
  }

  /** Callback cho scan variable theo instance. */
  @FunctionalInterface
  public interface VariableVisitor {
    void visit(com.workflowplatform.core.processinstance.pipeline.VariableState state);
  }

  /**
   * Scan toàn bộ CF VARIABLE, gọi visitor cho mỗi entry có piKey khớp. Composite key format:
   * [8-byte piKey][name bytes].
   */
  public void scanVariablesForInstance(long piKey, VariableVisitor visitor) {
    try (var it = db.newIterator(handles.get(KeySpace.VARIABLE))) {
      for (it.seekToFirst(); it.isValid(); it.next()) {
        byte[] k = it.key();
        if (k.length < 8) continue;
        long keyPiKey = ByteBuffer.wrap(k, 0, 8).order(ByteOrder.BIG_ENDIAN).getLong();
        if (keyPiKey != piKey) continue;
        try {
          var state =
              mapper.readValue(
                  it.value(),
                  com.workflowplatform.core.processinstance.pipeline.VariableState.class);
          visitor.visit(state);
        } catch (Exception ex) {
          LOG.warn("variable_state_decode_failed key={} error={}", keyPiKey, ex.getMessage());
        }
      }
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

  /** Put state với key tự định nghĩa (không phải long). Dùng cho variable composite key. */
  public void putRaw(KeySpace ks, byte[] rawKey, Object value, WriteBatch batch) {
    byte[] bytes = serialize(value);
    try {
      batch.put(handles.get(ks), rawKey, bytes);
    } catch (RocksDBException e) {
      throw new IllegalStateException("Failed to put ks=" + ks, e);
    }
    // Cache key dùng hex representation
    String cacheKey = bytesToHex(rawKey);
    cache.putRaw(ks, cacheKey, value);
  }

  private static String bytesToHex(byte[] bytes) {
    StringBuilder sb = new StringBuilder(bytes.length * 2);
    for (byte b : bytes) sb.append(String.format("%02x", b));
    return sb.toString();
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private static byte[] longKey(long k) {
    return ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putLong(k).array();
  }

  private static byte[] intKey(int k) {
    return ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(k).array();
  }
}
