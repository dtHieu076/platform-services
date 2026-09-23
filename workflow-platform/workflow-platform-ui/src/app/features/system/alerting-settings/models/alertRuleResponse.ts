export interface AlertRuleResponse { 
    id?: string;
    name?: string;
    metricType?: string;
    comparisonOperator?: string;
    thresholdValue?: number;
    windowMinutes?: number;
    notificationChannelIds?: Array<string>;
    enabled?: boolean;
    createdAt?: string;
}

