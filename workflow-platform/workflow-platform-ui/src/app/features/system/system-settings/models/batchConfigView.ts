export interface BatchConfigView {
  readonly size: number;
  readonly lingerMs: number;
  readonly maxBatchBytes: number;
  readonly checkpointInterval: number;
}
