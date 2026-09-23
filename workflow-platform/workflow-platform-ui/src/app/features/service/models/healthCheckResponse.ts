import { ProbeResult } from './probeResult';


export interface HealthCheckResponse { 
    serviceId?: string;
    checkedAt?: string;
    connectionStatus?: string;
    lastHeartbeatSecondsAgo?: number;
    probeResult?: ProbeResult;
}

