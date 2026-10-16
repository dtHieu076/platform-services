export interface PartitionAssignmentView {
  readonly virtualShardCount: number;
  readonly physicalShardCount: number;
  readonly pShardToVShards: Record<string, number[]>;
}

export interface ResizeResult {
  readonly virtualShardCount: number;
  readonly physicalShardCount: number;
  readonly startedAt: string;
  readonly completedAt: string;
}
