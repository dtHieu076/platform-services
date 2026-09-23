export interface WorkerResponse { 
    workerId?: string;
    serviceId?: string;
    serviceName?: string;
    grantedTopics?: Array<string>;
    maxJobs?: number;
    jobTimeoutMs?: number;
    registeredAt?: string;
    metadata?: { [key: string]: object; };
}

