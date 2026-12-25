export interface ProjectionShardPendingResponse {
  readonly physicalShardId: number;
  readonly pendingCount: number;
}

export interface ProjectionPendingResponse {
  readonly totalPendingCount: number;
  readonly physicalShardCount: number;
  readonly projectionTotalProjected: number;
  readonly projectionTotalFailed: number;
  readonly countAccuracy: 'EXACT_PER_SHARD';
  readonly sampledAt: string;
  readonly shards: readonly ProjectionShardPendingResponse[];
}

export type ProjectionStatus = 'loading' | 'synced' | 'pending' | 'unavailable';
