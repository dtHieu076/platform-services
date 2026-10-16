export type PipelineHealth = 'healthy' | 'warning' | 'critical';

export interface PipelineStatsResponse {
  readonly walLastAppendedSequence: number;
  readonly walLastDurableSequence: number;
  readonly walDurableLag: number;
  readonly inflightRecords: number;
  readonly maxInflightRecords: number;
  readonly virtualShardCount: number;
  readonly physicalShardCount: number;
  readonly batchSize: number;
  readonly batchLingerMs: number;
  readonly checkpointCount: number;
  readonly unresolvedDeadLetters: number;
  readonly sampledAt: string;
}
