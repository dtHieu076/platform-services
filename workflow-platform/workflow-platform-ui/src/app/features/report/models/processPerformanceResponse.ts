import { TrendPoint } from './trendPoint';


export interface ProcessPerformanceResponse { 
    processDefinitionId?: string;
    processName?: string;
    avgDurationMs?: number;
    medianDurationMs?: number;
    successRate?: number;
    successCount?: number;
    failureCount?: number;
    totalCount?: number;
    trend?: Array<TrendPoint>;
}

