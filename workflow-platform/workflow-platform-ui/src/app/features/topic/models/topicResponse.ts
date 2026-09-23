export interface TopicResponse { 
    id?: string;
    name?: string;
    description?: string;
    ownerTeamName?: string;
    lockTimeoutMs?: number;
    retryMaxCount?: number;
    usedByProcessCount?: number;
}

