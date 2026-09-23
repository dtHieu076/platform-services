export interface BulkTerminateResponse { 
    mode?: string;
    matchedCount?: number;
    affectedCount?: number;
    backgroundJobId?: string;
}

