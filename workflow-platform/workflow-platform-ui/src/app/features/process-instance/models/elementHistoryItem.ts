export interface RelatedJobItem {
  jobId: string;
  zeebeJobKey: number;
  status: string;
  workerInstanceId: string | null;
  retryCount: number | null;
  processingDurationMs: number | null;
  errorMessage: string | null;
}

export interface ElementHistoryItem {
  elementInstanceKey: number;
  elementId: string;
  elementName: string | null;
  elementType: string;
  state: string;
  enteredAt: string;
  exitedAt: string | null;
  assigneeServiceName: string | null;
  workerInstanceId: string | null;
  durationMs: number | null;
  inputVariables: Record<string, unknown> | null;
  outputVariables: Record<string, unknown> | null;
  relatedJob: RelatedJobItem | null;
  relatedIncidentIds: string[];
}
