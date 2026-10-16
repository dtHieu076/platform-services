/**
 * Response từ GET /api/v1/zeebe-export/pipeline/partitions.
 */
export interface PartitionAssignmentView {
  readonly virtualShardCount: number;
  readonly physicalShardCount: number;
  readonly pShardToVShards: Record<string, number[]>;
}
