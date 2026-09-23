export interface IncidentHistoryItem { 
    incidentId?: string;
    incidentType?: string;
    incidentMessage?: string;
    status?: string;
    retryAttempts?: number;
    resolvedAt?: string;
    resolutionNote?: string;
}

