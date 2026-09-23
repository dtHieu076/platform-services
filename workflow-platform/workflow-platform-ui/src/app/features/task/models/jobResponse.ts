export interface JobResponse { 
    id?: string;
    zeebeJobKey?: number;
    topicName?: string;
    processInstanceId?: string;
    processKey?: string;
    businessKey?: string;
    elementId?: string;
    elementName?: string;
    status?: string;
    lockedByServiceName?: string;
    lockExpiryTime?: string;
    retryCount?: number;
    retryRemaining?: number;
    processingDurationMs?: number;
    errorMessage?: string;
    createdAt?: string;
    completedAt?: string;
}

