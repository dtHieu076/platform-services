import { TopFailingProcess } from './topFailingProcess';


export interface DashboardOverviewResponse { 
    runningInstanceCount?: number;
    openIncidentCount?: number;
    jobThroughputPerMinute?: number;
    topFailingProcesses?: Array<TopFailingProcess>;
    serviceOnlineCount?: number;
    serviceOfflineCount?: number;
    syncConsumerLagSeconds?: number;
}

