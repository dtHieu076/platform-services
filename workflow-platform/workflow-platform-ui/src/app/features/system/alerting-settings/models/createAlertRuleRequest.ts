export interface CreateAlertRuleRequest { 
    name?: string;
    metricType?: string;
    comparisonOperator?: string;
    thresholdValue?: number;
    windowMinutes?: number;
    notificationChannelIds?: Array<string>;
    ownerTeamId?: string;
    enabled?: boolean;
}

