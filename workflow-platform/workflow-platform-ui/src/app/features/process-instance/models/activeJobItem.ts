export interface ActiveJobItem { 
    jobId?: string;
    zeebeJobKey?: number;
    topicName?: string;
    elementId?: string;
    elementName?: string;
    status?: string;
    lockedByService?: string;
    lockExpiryTime?: string;
    retryRemaining?: number;
    createdAt?: string;
}

