package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Mapping {@code vShardId → pShardId} tính bằng {@link JumpConsistentHash}.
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

    /**
     * Build mapping từ {@code (V, P)} bằng Jump Consistent Hash.
     *
     * @param virtualShardCount số virtual shard {@code V > 0}
     * @param physicalShardCount số physical shard {@code P > 0}
     * @throws IllegalArgumentException nếu tham số không dương
     */
    public static PartitionAssignment build(int virtualShardCount, int physicalShardCount) {
        if (virtualShardCount <= 0) {
            throw new IllegalArgumentException(
                    "virtualShardCount phải dương, hiện tại: " + virtualShardCount);
        }
        if (physicalShardCount <= 0) {
            throw new IllegalArgumentException(
                    "physicalShardCount phải dương, hiện tại: " + physicalShardCount);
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

        // Freeze inner lists — outer vẫn là ArrayList nhưng không expose ra ngoài.
        List<List<Integer>> immutableReverse = new ArrayList<>(physicalShardCount);
        for (List<Integer> inner : reverse) {
            immutableReverse.add(List.copyOf(inner));
        }

        return new PartitionAssignment(
                virtualShardCount, physicalShardCount, map, immutableReverse);
    }

    //--- QUERY ---
    public int virtualShardCount() {
        return virtualShardCount;
    }

    public int physicalShardCount() {
        return physicalShardCount;
    }

    /**
     * pShard đang consume {@code vShardId}.
     *
     * @throws IllegalArgumentException nếu {@code vShardId} ngoài {@code [0, V)}
     */
    public int physicalShardFor(int vShardId) {
        if (vShardId < 0 || vShardId >= virtualShardCount) {
            throw new IllegalArgumentException("vShardId ngoài phạm vi: " + vShardId);
        }
        return vShardToPShard[vShardId];
    }

    /**
     * Danh sách vShard thuộc {@code pShardId}.
     *
     * @throws IllegalArgumentException nếu {@code pShardId} ngoài {@code [0, P)}
     */
    public List<Integer> virtualShardsFor(int pShardId) {
        if (pShardId < 0 || pShardId >= physicalShardCount) {
            throw new IllegalArgumentException("pShardId ngoài phạm vi: " + pShardId);
        }
        return pShardToVShards.get(pShardId);
    }

    /**
     * Tính tập vShard cần chuyển từ assignment cũ sang assignment mới — dùng cho logging/metrics
     * trong {@link ResizeCoordinator}.
     *
     * @param old assignment trước resize
     * @return map {@code oldPShardId → list vShard cần rời đi}
     * @throws IllegalArgumentException nếu {@code virtualShardCount} giữa 2 assignment khác nhau
     * @throws NullPointerException nếu {@code old} null
     */
    public Map<Integer, List<Integer>> computeMovements(PartitionAssignment old) {
        Objects.requireNonNull(old, "old");
        if (old.virtualShardCount != this.virtualShardCount) {
            throw new IllegalArgumentException(
                    "virtualShardCount thay đổi: " + old.virtualShardCount + " → " + this.virtualShardCount);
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