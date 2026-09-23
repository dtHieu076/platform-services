export interface ServicePerformanceResponse { 
    serviceId?: string;
    serviceName?: string;
    throughput?: number;
    errorRate?: number;
    avgResponseTimeMs?: number;
}

