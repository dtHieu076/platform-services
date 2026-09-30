export type ServiceCommunicationMode =
    | 'rest_polling'
    | 'kafka';

export interface ServiceTransportConfiguration {
    commandTopic: string;
    resultTopic: string;
}

export interface ServiceLoadLimits {
    maxConcurrentTasks: number;
    maxTasksPerSecond: number;
}

export interface RegisterServiceRequest {
    serviceId: string;
    displayName: string;
    description: string;
    ownerTeamId: string;
    communicationMode: ServiceCommunicationMode;
    transportConfiguration:
    | ServiceTransportConfiguration
    | null;
    loadLimits: ServiceLoadLimits;
}