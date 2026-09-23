export interface Stats { 
    totalJobsProcessed?: number;
    successCount?: number;
    failureCount?: number;
    successRate?: number;
    avgProcessingDurationMs?: number;
    p95ProcessingDurationMs?: number;
    currentOpenIncidentCount?: number;
}

