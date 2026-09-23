export interface BackgroundJobResponse { 
    id?: string;
    jobType?: string;
    status?: string;
    matchedCount?: number;
    affectedCount?: number;
    failedCount?: number;
    progress?: number;
    errorMessage?: string;
    createdAt?: string;
    startedAt?: string;
    completedAt?: string;
    /** @deprecated */
    result?: { [key: string]: object; };
}

