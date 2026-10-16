export type PipelineHealth = 'healthy' | 'warning' | 'critical';

/**
 * Response từ GET /api/v1/zeebe-export/pipeline/stats.
 * Snapshot của Zeebe Export Pipeline tại một thời điểm.
 */
export interface PipelineStatsResponse {
  // ── WAL (Write-Ahead Log) ──
  readonly walLastAppendedSequence: number;
  readonly walLastDurableSequence: number;
  readonly walDurableLag: number;

  // ── Backpressure ──
  readonly inflightRecords: number;
  readonly maxInflightRecords: number;

  // ── Partition ──
  readonly virtualShardCount: number;
  readonly physicalShardCount: number;

  // ── Batch ──
  readonly batchSize: number;
  readonly batchLingerMs: number;

  // ── Checkpoint & Dead letter ──
  readonly checkpointCount: number;
  readonly unresolvedDeadLetters: number;

  // ── Metadata ──
  readonly sampledAt: string;
}

/** Derived health — tính từ PipelineStatsResponse */
export interface PipelineHealthView {
  readonly level: PipelineHealth;
  readonly durabilityPct: number; // % sequence đã fsync
  readonly backpressurePct: number; // % inflight / max
}
