package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mapping vShardId → pShardId, được tính bằng Jump Consistent Hash.
 *
 * <p>Class này là immutable sau khi build; khi cần thay đổi physical shard count, tạo instance mới
 * và swap reference.
 *
 * <p><b>Bất biến:</b>
 *
 * <ul>
 *   <li>Mọi vShard trong [0, V) đều có đúng một pShard.
 *   <li>Hash là deterministic: cùng (vShard, P) luôn cho cùng pShard.
 *   <li>Số pShard thực tế có thể nhỏ hơn P nếu distribution không đều — nhưng với jump hash và
 *       V=1024, phân bố rất tốt.
 * </ul>
 */
public final class PartitionAssignment {

  private final int virtualShardCount;
  private final int physicalShardCount;
  private final int[] vShardToPShard;
  private final List<List<Integer>> pShardToVShards;

  private PartitionAssignment(
      int virtualShardCount,
      int physicalShardCount,
      int[] vShardToPShard,
      List<List<Integer>> pShardToVShards) {
    this.virtualShardCount = virtualShardCount;
    this.physicalShardCount = physicalShardCount;
    this.vShardToPShard = vShardToPShard;
    this.pShardToVShards = pShardToVShards;
  }

  // ============================================================
  // FACTORY
  // ============================================================

  public static PartitionAssignment build(int virtualShardCount, int physicalShardCount) {
    if (virtualShardCount <= 0) {
      throw new IllegalArgumentException("virtualShardCount must be positive");
    }
    if (physicalShardCount <= 0) {
      throw new IllegalArgumentException("physicalShardCount must be positive");
    }

    int[] map = new int[virtualShardCount];
    List<List<Integer>> reverse = new ArrayList<>(physicalShardCount);
    for (int i = 0; i < physicalShardCount; i++) {
      reverse.add(new ArrayList<>());
    }

    for (int v = 0; v < virtualShardCount; v++) {
      int p = JumpConsistentHash.hash(v, physicalShardCount);
      map[v] = p;
      reverse.get(p).add(v);
    }

    // Freeze inner lists
    List<List<Integer>> immutableReverse = new ArrayList<>(physicalShardCount);
    for (List<Integer> inner : reverse) {
      immutableReverse.add(List.copyOf(inner));
    }

    return new PartitionAssignment(virtualShardCount, physicalShardCount, map, immutableReverse);
  }

  // ============================================================
  // QUERY
  // ============================================================

  public int virtualShardCount() {
    return virtualShardCount;
  }

  public int physicalShardCount() {
    return physicalShardCount;
  }

  public int physicalShardFor(int vShardId) {
    if (vShardId < 0 || vShardId >= virtualShardCount) {
      throw new IllegalArgumentException("vShardId out of range: " + vShardId);
    }
    return vShardToPShard[vShardId];
  }

  public List<Integer> virtualShardsFor(int pShardId) {
    if (pShardId < 0 || pShardId >= physicalShardCount) {
      throw new IllegalArgumentException("pShardId out of range: " + pShardId);
    }
    return pShardToVShards.get(pShardId);
  }

  /**
   * Tính tập vShard cần chuyển từ assignment cũ sang assignment mới.
   *
   * @return map oldPShardId → list vShard cần rời đi
   */
  public Map<Integer, List<Integer>> computeMovements(PartitionAssignment old) {
    if (old.virtualShardCount != this.virtualShardCount) {
      throw new IllegalArgumentException(
          "virtual shard count changed: " + old.virtualShardCount + " → " + this.virtualShardCount);
    }

    Map<Integer, List<Integer>> movements = new HashMap<>();
    for (int v = 0; v < virtualShardCount; v++) {
      int oldP = old.physicalShardFor(v);
      int newP = this.physicalShardFor(v);
      if (oldP != newP) {
        movements.computeIfAbsent(oldP, k -> new ArrayList<>()).add(v);
      }
    }
    return movements;
  }
}
