export interface UpdateTopicConfigRequest { 
    lockTimeoutMs?: number;
    retryMaxCount?: number;
    retryBackoffStrategy?: string;
    retryInitialIntervalMs?: number;
    retryBackoffMultiplier?: number;
    retryMaxIntervalMs?: number;
}

